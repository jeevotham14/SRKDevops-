package com.srkdevops.placementtracker.ui.model

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.srkdevops.placementtracker.data.ApiClient
import com.srkdevops.placementtracker.data.ApiException
import com.srkdevops.placementtracker.data.GroupVoiceCallEngine
import com.srkdevops.placementtracker.data.SecureSessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.WebSocket
import org.json.JSONObject

class PlacementAppState(
    context: Context,
    private val sessionStore: SecureSessionStore,
    private val api: ApiClient,
    private val scope: CoroutineScope
) {
    var currentUser by mutableStateOf<UserProfile?>(null)
        private set

    var isRestoringSession by mutableStateOf(true)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var isLiveConnected by mutableStateOf(false)
        private set

    var serverUrl by mutableStateOf(sessionStore.getServerUrl())
        private set

    var coordinatorDashboard by mutableStateOf(CoordinatorDashboardData())
        private set

    var adminDashboard by mutableStateOf(AdminDashboardData())
        private set

    var chatMemberCount by mutableIntStateOf(1)
        private set

    val students = mutableStateListOf<Student>()
    val companyCalls = mutableStateListOf<CompanyCall>()
    val hrContacts = mutableStateListOf<HrContact>()
    val chatMessages = mutableStateListOf<ChatMessage>()
    val voiceCallParticipants = mutableStateListOf<VoiceParticipant>()
    val notifications = mutableStateListOf<NotificationItem>()

    var seenNotificationIds by mutableStateOf<Set<String>>(emptySet())
        private set

    val unseenNotifications: List<NotificationItem>
        get() = notifications.filter { it.id !in seenNotificationIds }

    val unreadNotificationsCount: Int
        get() = unseenNotifications.size

    var isVoiceCallActive by mutableStateOf(false)
        private set

    var isInVoiceCall by mutableStateOf(false)
        private set

    var isMicMuted by mutableStateOf(false)
        private set

    var isSpeakerOn by mutableStateOf(true)
        private set

    var voiceCallDurationSeconds by mutableIntStateOf(0)
        private set

    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var callTimerJob: Job? = null

    private val voiceEngine = GroupVoiceCallEngine(context) { json ->
        webSocket?.send(json.toString()) == true
    }

    fun updateServerUrl(url: String) {
        sessionStore.saveServerUrl(url)
        serverUrl = sessionStore.getServerUrl()
    }

    suspend fun restoreSessionIfPresent(): UserProfile? {
        isRestoringSession = true
        val token = sessionStore.getToken()
        if (token.isNullOrBlank()) {
            isRestoringSession = false
            return null
        }

        return try {
            val res = api.get("/api/auth/me")
            val user = parseUser(res.getJSONObject("user"))
            currentUser = user
            loadSeenNotificationsForUser(user)
            connectRealtime(token)
            refreshAll()
            user
        } catch (_: Exception) {
            sessionStore.clearToken()
            currentUser = null
            null
        } finally {
            isRestoringSession = false
        }
    }

    suspend fun login(email: String, password: String, role: UserRole): UserProfile {
        isLoading = true
        try {
            val body = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .put("role", role.apiValue)
            val res = api.post("/api/auth/login", body, authenticated = false)
            val token = res.getString("token")
            val user = parseUser(res.getJSONObject("user"))
            sessionStore.saveToken(token)
            currentUser = user
            loadSeenNotificationsForUser(user)
            connectRealtime(token)
            refreshAll()
            return user
        } finally {
            isLoading = false
        }
    }

    suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        role: UserRole,
        adminIdentifier: String
    ): UserProfile {
        isLoading = true
        try {
            val body = JSONObject()
                .put("name", name.trim())
                .put("email", email.trim())
                .put("phone", phone.trim())
                .put("password", password)
                .put("confirmPassword", confirmPassword)
                .put("role", role.apiValue)
                .put("adminIdentifier", adminIdentifier.trim())

            val res = api.post("/api/auth/register", body, authenticated = false)
            val token = res.getString("token")
            val user = parseUser(res.getJSONObject("user"))
            sessionStore.saveToken(token)
            currentUser = user
            loadSeenNotificationsForUser(user)
            connectRealtime(token)
            refreshAll()
            return user
        } finally {
            isLoading = false
        }
    }

    fun logout() {
        leaveVoiceCall()
        reconnectJob?.cancel()
        webSocket?.close(1000, "Logout")
        webSocket = null
        isLiveConnected = false
        sessionStore.clearToken()
        currentUser = null
        coordinatorDashboard = CoordinatorDashboardData()
        adminDashboard = AdminDashboardData()
        students.clear()
        companyCalls.clear()
        hrContacts.clear()
        chatMessages.clear()
        voiceCallParticipants.clear()
        notifications.clear()
        seenNotificationIds = emptySet()
        isVoiceCallActive = false
    }

    private fun userNotifKey(user: UserProfile): String = "${user.role.apiValue}_${user.id}"

    private fun loadSeenNotificationsForUser(user: UserProfile) {
        seenNotificationIds = sessionStore.getSeenNotificationIds(userNotifKey(user))
    }

    fun markNotificationsSeen() {
        val user = currentUser ?: return
        val currentIds = notifications.map { it.id }.filter { it.isNotBlank() }
        if (currentIds.isEmpty()) return
        val updated = (seenNotificationIds + currentIds).toList().takeLast(200).toSet()
        seenNotificationIds = updated
        sessionStore.saveSeenNotificationIds(userNotifKey(user), updated)
    }

    fun joinVoiceCall(): Boolean {
        if (currentUser == null) return false
        if (isInVoiceCall) return true
        if (!isLiveConnected || webSocket == null) {
            val token = sessionStore.getToken()
            if (!token.isNullOrBlank()) {
                connectRealtime(token)
            }
        }
        val started = voiceEngine.start(initialMuted = false, initialSpeaker = isSpeakerOn)
        if (!started) return false

        isMicMuted = false
        isInVoiceCall = true
        voiceCallDurationSeconds = 0
        callTimerJob?.cancel()
        callTimerJob = scope.launch {
            while (isInVoiceCall) {
                delay(1000)
                voiceCallDurationSeconds += 1
            }
        }
        webSocket?.send(
            JSONObject()
                .put("type", "VOICE_JOIN")
                .put("muted", false)
                .toString()
        )
        return true
    }

    fun leaveVoiceCall() {
        if (!isInVoiceCall) {
            voiceEngine.stop()
            return
        }
        isInVoiceCall = false
        callTimerJob?.cancel()
        callTimerJob = null
        voiceCallDurationSeconds = 0
        voiceEngine.stop()
        webSocket?.send(JSONObject().put("type", "VOICE_LEAVE").toString())
    }

    fun toggleVoiceMute() {
        val next = !isMicMuted
        isMicMuted = next
        voiceEngine.setMuted(next)
        if (isInVoiceCall) {
            webSocket?.send(
                JSONObject()
                    .put("type", "VOICE_MUTE")
                    .put("muted", next)
                    .toString()
            )
        }
    }

    fun toggleSpeakerphone() {
        val next = !isSpeakerOn
        isSpeakerOn = next
        voiceEngine.setSpeakerphone(next)
    }

    suspend fun refreshAll() {
        val user = currentUser ?: return
        try {
            if (user.role == UserRole.ADMIN) {
                fetchAdminDashboard()
            }
            fetchCoordinatorDashboard()
            fetchStudents()
            fetchCalls()
            fetchHrContacts()
            fetchChat()
            fetchNotifications()
        } catch (e: ApiException) {
            if (e.statusCode == 401) {
                logout()
            }
            throw e
        }
    }

    suspend fun fetchCoordinatorDashboard() {
        val res = api.get("/api/dashboard/coordinator")
        val arr = res.optJSONArray("updates")
        val updates = parseDashboardStudents(arr)
        coordinatorDashboard = CoordinatorDashboardData(
            assignedStudents = res.optInt("assignedStudents", 0),
            companyCalls = res.optInt("companyCalls", 0),
            feedbackReceived = res.optInt("feedbackReceived", 0),
            hrContactsCount = res.optInt("hrContactsCount", 0),
            updates = updates
        )
    }

    suspend fun fetchAdminDashboard() {
        if (currentUser?.role != UserRole.ADMIN) return
        val res = api.get("/api/dashboard/admin")
        val arr = res.optJSONArray("coordinatorPerformance")
        val list = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CoordinatorPerformance(
                            id = o.getLong("id"),
                            name = o.getString("name"),
                            email = o.optString("email", ""),
                            phone = o.optString("phone", ""),
                            studentsCount = o.optInt("studentsCount", 0),
                            callsCount = o.optInt("callsCount", 0),
                            totalCallsCount = o.optInt("totalCallsCount", 0)
                        )
                    )
                }
            }
        }
        val detailsArr = res.optJSONArray("coordinatorDetails")
        val details = buildList {
            if (detailsArr != null) {
                for (i in 0 until detailsArr.length()) {
                    val d = detailsArr.getJSONObject(i)
                    add(
                        CoordinatorPlacementDetail(
                            coordinatorId = if (d.isNull("coordinatorId")) null else d.getLong("coordinatorId"),
                            coordinatorName = d.optString("coordinatorName", "Coordinator"),
                            coordinatorEmail = d.optString("coordinatorEmail", ""),
                            coordinatorPhone = d.optString("coordinatorPhone", ""),
                            students = parseDashboardStudents(d.optJSONArray("students"))
                        )
                    )
                }
            }
        }
        adminDashboard = AdminDashboardData(
            adminCode = res.optString("adminCode", currentUser?.adminCode.orEmpty()),
            totalStudents = res.optInt("totalStudents", 0),
            coordinatorsCount = res.optInt("coordinatorsCount", 0),
            companyCalls = res.optInt("companyCalls", 0),
            feedbackReceived = res.optInt("feedbackReceived", 0),
            coordinatorPerformance = list,
            coordinatorDetails = details
        )
    }

    private fun parseDashboardStudents(arr: org.json.JSONArray?): List<DashboardStudentUpdate> = buildList {
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val compArr = o.optJSONArray("companies")
                val companies = buildList {
                    if (compArr != null) {
                        for (j in 0 until compArr.length()) {
                            val c = compArr.getJSONObject(j)
                            add(
                                CompanyFeedbackEntry(
                                    kind = ActivityKind.CALL,
                                    sourceId = c.getLong("sourceId"),
                                    companyName = c.getString("companyName"),
                                    roleTitle = c.optString("roleTitle", ""),
                                    dateTime = c.optString("dateTime", ""),
                                    statusLabel = "Call Logged",
                                    feedback = c.optString("feedback", "")
                                )
                            )
                        }
                    }
                }
                add(
                    DashboardStudentUpdate(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        track = o.optString("track", "DevOps Trainee"),
                        phone = o.optString("phone", ""),
                        email = o.optString("email", ""),
                        placementStatus = o.optString("placementStatus", "ACTIVE"),
                        managedByName = o.optString("managedByName", ""),
                        sharedDate = o.optString("sharedDate", ""),
                        callsCount = o.optInt("callsCount", 0),
                        companies = companies
                    )
                )
            }
        }
    }

    suspend fun fetchStudents() {
        val res = api.get("/api/students")
        val arr = res.optJSONArray("students")
        val parsed = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val palette = AvatarPalette.pairs[i % AvatarPalette.pairs.size]
                    add(
                        Student(
                            id = o.getLong("id"),
                            coordinatorId = if (o.isNull("coordinatorId")) null else o.getLong("coordinatorId"),
                            managedByName = o.optString("managedByName", ""),
                            name = o.getString("name"),
                            track = o.optString("track", "DevOps Trainee"),
                            email = o.optString("email", ""),
                            phone = o.optString("phone", ""),
                            placementStatus = o.optString("placementStatus", "ACTIVE"),
                            sharedDate = o.optString("sharedDate", ""),
                            callsCount = o.optInt("callsCount", 0),
                            avatarBg = palette.first,
                            avatarTextColor = palette.second
                        )
                    )
                }
            }
        }
        students.clear()
        students.addAll(parsed)
    }

    suspend fun createStudent(
        name: String,
        track: String,
        email: String = "",
        phone: String = "",
        coordinatorId: Long? = null
    ) {
        val body = JSONObject()
            .put("name", name.trim())
            .put("track", track.trim().ifBlank { "DevOps Trainee" })
            .put("email", email.trim())
            .put("phone", phone.trim())
            .put("placementStatus", "ACTIVE")
        if (coordinatorId != null) {
            body.put("coordinatorId", coordinatorId)
        }
        api.post("/api/students", body)
        refreshAll()
    }

    suspend fun updateStudent(
        studentId: Long,
        name: String,
        track: String,
        email: String,
        phone: String,
        placementStatus: String
    ) {
        val body = JSONObject()
            .put("name", name.trim())
            .put("track", track.trim().ifBlank { "DevOps Trainee" })
            .put("email", email.trim())
            .put("phone", phone.trim())
            .put("placementStatus", placementStatus)
        api.put("/api/students/$studentId", body)
        refreshAll()
    }

    suspend fun deleteStudent(studentId: Long) {
        api.delete("/api/students/$studentId")
        refreshAll()
    }

    suspend fun fetchCalls() {
        val res = api.get("/api/calls")
        val arr = res.optJSONArray("calls")
        val parsed = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CompanyCall(
                            id = o.getLong("id"),
                            studentId = o.getLong("studentId"),
                            studentName = o.getString("studentName"),
                            loggedByName = o.optString("loggedByName", ""),
                            companyName = o.getString("companyName"),
                            hrName = o.getString("hrName"),
                            hrPhone = o.getString("hrPhone"),
                            hrEmail = o.optString("hrEmail", ""),
                            dateTime = o.getString("callDateTime"),
                            remarks = o.optString("remarks", "")
                        )
                    )
                }
            }
        }
        companyCalls.clear()
        companyCalls.addAll(parsed)
    }

    suspend fun saveCompanyCall(
        callId: Long?,
        studentId: Long,
        companyName: String,
        hrName: String,
        hrPhone: String,
        hrEmail: String,
        callDateTime: String,
        remarks: String
    ) {
        val body = JSONObject()
            .put("studentId", studentId)
            .put("companyName", companyName.trim())
            .put("hrName", hrName.trim())
            .put("hrPhone", hrPhone.trim())
            .put("hrEmail", hrEmail.trim())
            .put("callDateTime", callDateTime.trim())
            .put("remarks", remarks.trim())

        if (callId == null) {
            api.post("/api/calls", body)
        } else {
            api.put("/api/calls/$callId", body)
        }
        refreshAll()
    }

    suspend fun fetchHrContacts() {
        val res = api.get("/api/hr")
        val arr = res.optJSONArray("hrContacts")
        val parsed = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        HrContact(
                            id = o.getLong("id"),
                            companyName = o.getString("companyName"),
                            hrName = o.getString("hrName"),
                            phone = o.getString("phone"),
                            email = o.optString("email", ""),
                            sharedBy = o.optString("sharedBy", ""),
                            sharedAt = o.optString("sharedAt", "")
                        )
                    )
                }
            }
        }
        hrContacts.clear()
        hrContacts.addAll(parsed)
    }

    suspend fun saveHrContact(
        hrId: Long?,
        companyName: String,
        hrName: String,
        phone: String,
        email: String
    ) {
        val body = JSONObject()
            .put("companyName", companyName.trim())
            .put("hrName", hrName.trim())
            .put("phone", phone.trim())
            .put("email", email.trim())

        if (hrId == null) {
            api.post("/api/hr", body)
        } else {
            api.put("/api/hr/$hrId", body)
        }
        refreshAll()
    }

    private fun JSONObject.safeString(key: String): String {
        if (isNull(key)) return ""
        val value = optString(key, "")
        return if (value.equals("null", ignoreCase = true)) "" else value
    }

    suspend fun fetchChat() {
        val res = api.get("/api/chat")
        chatMemberCount = res.optInt("memberCount", 1)
        val arr = res.optJSONArray("messages")
        val parsed = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val senderName = o.safeString("senderName").ifBlank { "Member" }
                    val palette = AvatarPalette.pairs[Math.abs(senderName.hashCode()) % AvatarPalette.pairs.size]
                    val initials = senderName.split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .map { it.first().uppercaseChar() }
                        .joinToString("")
                        .ifBlank { "?" }
                    add(
                        ChatMessage(
                            id = o.getLong("id"),
                            senderName = senderName,
                            senderInitials = initials,
                            senderColor = palette.second,
                            senderBg = palette.first,
                            text = o.safeString("text"),
                            time = o.safeString("time"),
                            isMine = o.optBoolean("isMine", false),
                            attachment = null
                        )
                    )
                }
            }
        }
        chatMessages.clear()
        chatMessages.addAll(parsed)

        runCatching {
            val callStateRes = api.get("/api/chat/call-state")
            applyVoiceStateJson(callStateRes)
        }
    }

    suspend fun fetchNotifications() {
        val res = api.get("/api/dashboard/notifications")
        val arr = res.optJSONArray("notifications")
        val parsed = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        NotificationItem(
                            id = o.safeString("id"),
                            category = o.safeString("category").ifBlank { "CALL" },
                            targetId = o.optLong("targetId", -1L),
                            title = o.safeString("title"),
                            subtitle = o.safeString("subtitle"),
                            feedback = o.safeString("feedback"),
                            timeLabel = o.safeString("timeLabel"),
                            isToday = o.optBoolean("isToday", false),
                            timestampMs = o.optLong("timestampMs", 0L)
                        )
                    )
                }
            }
        }
        notifications.clear()
        notifications.addAll(parsed)
    }

    suspend fun sendChatMessage(text: String) {
        val body = JSONObject().put("text", text.trim())
        api.post("/api/chat", body)
        fetchChat()
    }

    fun activitiesForStudent(studentId: Long): List<StudentActivityItem> {
        return companyCalls.filter { it.studentId == studentId }.map {
            StudentActivityItem(
                id = "call_${it.id}",
                sourceId = it.id,
                studentId = studentId,
                companyName = it.companyName,
                roleTitle = "HR: ${it.hrName}",
                kind = ActivityKind.CALL,
                timestamp = it.dateTime,
                notes = it.remarks
            )
        }
    }

    private fun applyVoiceStateJson(json: JSONObject) {
        isVoiceCallActive = json.optBoolean("active", false)
        val arr = json.optJSONArray("participants")
        val list = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val p = arr.getJSONObject(i)
                    add(
                        VoiceParticipant(
                            key = p.optString("key", ""),
                            name = p.optString("name", "Member"),
                            role = UserRole.fromApi(p.optString("role", "COORDINATOR")),
                            muted = p.optBoolean("muted", false)
                        )
                    )
                }
            }
        }
        voiceCallParticipants.clear()
        voiceCallParticipants.addAll(list)
    }

    private fun connectRealtime(token: String) {
        reconnectJob?.cancel()
        webSocket?.close(1000, "Reconnect")
        webSocket = api.connectWebSocket(
            token = token,
            onMessage = { json ->
                when (json.optString("type")) {
                    "VOICE_AUDIO" -> {
                        voiceEngine.onRemoteAudio(
                            senderKey = json.optString("senderKey", ""),
                            base64Pcm = json.optString("data", "")
                        )
                    }
                    "VOICE_STATE" -> {
                        scope.launch(Dispatchers.Main) {
                            applyVoiceStateJson(json)
                        }
                    }
                    "DATA_UPDATED", "CHAT_MESSAGE" -> {
                        scope.launch(Dispatchers.Main) {
                            runCatching { refreshAll() }
                        }
                    }
                }
            },
            onStateChanged = { connected ->
                scope.launch(Dispatchers.Main) {
                    isLiveConnected = connected
                    if (connected && isInVoiceCall) {
                        webSocket?.send(
                            JSONObject()
                                .put("type", "VOICE_JOIN")
                                .put("muted", isMicMuted)
                                .toString()
                        )
                    }
                    if (!connected && currentUser != null) {
                        scheduleReconnect()
                    }
                }
            }
        )
    }

    private fun scheduleReconnect() {
        if (reconnectJob?.isActive == true) return
        reconnectJob = scope.launch {
            delay(4000)
            val token = sessionStore.getToken()
            if (!token.isNullOrBlank() && currentUser != null) {
                connectRealtime(token)
            }
        }
    }

    private fun parseUser(o: JSONObject): UserProfile {
        return UserProfile(
            id = o.getLong("id"),
            adminId = o.optLong("adminId", o.getLong("id")),
            name = o.getString("name"),
            email = o.getString("email"),
            phone = o.optString("phone", ""),
            role = UserRole.fromApi(o.getString("role")),
            adminCode = o.optString("adminCode", ""),
            adminName = o.optString("adminName", "")
        )
    }
}
