package com.srkdevops.placementtracker.ui.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.srkdevops.placementtracker.data.ApiClient
import com.srkdevops.placementtracker.data.ApiException
import com.srkdevops.placementtracker.data.SecureSessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.WebSocket
import org.json.JSONObject

class PlacementAppState(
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
    val interviews = mutableStateListOf<InterviewItem>()
    val hrContacts = mutableStateListOf<HrContact>()
    val chatMessages = mutableStateListOf<ChatMessage>()

    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null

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
            connectRealtime(token)
            refreshAll()
            return user
        } finally {
            isLoading = false
        }
    }

    fun logout() {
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
        interviews.clear()
        hrContacts.clear()
        chatMessages.clear()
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
            fetchInterviews()
            fetchHrContacts()
            fetchChat()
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
            interviewsCount = res.optInt("interviewsCount", 0),
            feedbackReceived = res.optInt("feedbackReceived", 0),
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
                            interviewsCount = o.optInt("interviewsCount", 0)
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
            interviewsCount = res.optInt("interviewsCount", 0),
            selectedCount = res.optInt("selectedCount", 0),
            feedbackPending = res.optInt("feedbackPending", 0),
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
                            val kindStr = c.optString("kind", "CALL")
                            val rawStatus = c.optString("status", "CALL_LOGGED")
                            val statusLabel = if (kindStr == "INTERVIEW") {
                                InterviewStatus.fromApi(rawStatus).label
                            } else {
                                "Call Logged"
                            }
                            add(
                                CompanyFeedbackEntry(
                                    kind = if (kindStr == "INTERVIEW") ActivityKind.INTERVIEW else ActivityKind.CALL,
                                    sourceId = c.getLong("sourceId"),
                                    companyName = c.getString("companyName"),
                                    roleTitle = c.optString("roleTitle", ""),
                                    dateTime = c.optString("dateTime", ""),
                                    statusLabel = statusLabel,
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
                        interviewsCount = o.optInt("interviewsCount", 0),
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
                            interviewsCount = o.optInt("interviewsCount", 0),
                            pendingCount = o.optInt("pendingCount", 0),
                            selectedCount = o.optInt("selectedCount", 0),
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

    suspend fun fetchInterviews() {
        val res = api.get("/api/interviews")
        val arr = res.optJSONArray("interviews")
        val parsed = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        InterviewItem(
                            id = o.getLong("id"),
                            studentId = o.getLong("studentId"),
                            companyName = o.getString("companyName"),
                            studentName = o.getString("studentName"),
                            roleTitle = o.getString("roleTitle"),
                            dateTime = o.getString("interviewDateTime"),
                            status = InterviewStatus.fromApi(o.optString("status", "SCHEDULED")),
                            feedback = o.optString("feedback", "")
                        )
                    )
                }
            }
        }
        interviews.clear()
        interviews.addAll(parsed)
    }

    suspend fun saveInterview(
        interviewId: Long?,
        studentId: Long,
        companyName: String,
        roleTitle: String,
        interviewDateTime: String,
        status: InterviewStatus,
        feedback: String
    ) {
        val body = JSONObject()
            .put("studentId", studentId)
            .put("companyName", companyName.trim())
            .put("roleTitle", roleTitle.trim())
            .put("interviewDateTime", interviewDateTime.trim())
            .put("status", status.apiValue)
            .put("feedback", feedback.trim())

        if (interviewId == null) {
            api.post("/api/interviews", body)
        } else {
            api.put("/api/interviews/$interviewId", body)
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

    suspend fun fetchChat() {
        val res = api.get("/api/chat")
        chatMemberCount = res.optInt("memberCount", 1)
        val arr = res.optJSONArray("messages")
        val parsed = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val senderName = o.getString("senderName")
                    val palette = AvatarPalette.pairs[Math.abs(senderName.hashCode()) % AvatarPalette.pairs.size]
                    val initials = senderName.split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .map { it.first().uppercaseChar() }
                        .joinToString("")
                        .ifBlank { "?" }
                    val attachName = o.optString("attachmentName", "")
                    val attachSize = o.optString("attachmentSize", "")
                    add(
                        ChatMessage(
                            id = o.getLong("id"),
                            senderName = senderName,
                            senderInitials = initials,
                            senderColor = palette.second,
                            senderBg = palette.first,
                            text = o.optString("text", ""),
                            time = o.optString("time", ""),
                            isMine = o.optBoolean("isMine", false),
                            attachment = if (attachName.isNotBlank()) {
                                ChatAttachment(attachName, attachSize.ifBlank { "File" })
                            } else null
                        )
                    )
                }
            }
        }
        chatMessages.clear()
        chatMessages.addAll(parsed)
    }

    suspend fun sendChatMessage(text: String) {
        val body = JSONObject().put("text", text.trim())
        api.post("/api/chat", body)
        fetchChat()
    }

    fun activitiesForStudent(studentId: Long): List<StudentActivityItem> {
        val callItems = companyCalls.filter { it.studentId == studentId }.map {
            StudentActivityItem(
                id = "call_${it.id}",
                sourceId = it.id,
                studentId = studentId,
                companyName = it.companyName,
                roleTitle = "HR: ${it.hrName}",
                kind = ActivityKind.CALL,
                timestamp = it.dateTime,
                status = null,
                notes = it.remarks
            )
        }
        val interviewItems = interviews.filter { it.studentId == studentId }.map {
            StudentActivityItem(
                id = "iv_${it.id}",
                sourceId = it.id,
                studentId = studentId,
                companyName = it.companyName,
                roleTitle = it.roleTitle,
                kind = ActivityKind.INTERVIEW,
                timestamp = it.dateTime,
                status = it.status,
                notes = it.feedback
            )
        }
        return interviewItems + callItems
    }

    private fun connectRealtime(token: String) {
        reconnectJob?.cancel()
        webSocket?.close(1000, "Reconnect")
        webSocket = api.connectWebSocket(
            token = token,
            onEvent = { _ ->
                scope.launch(Dispatchers.Main) {
                    runCatching { refreshAll() }
                }
            },
            onStateChanged = { connected ->
                scope.launch(Dispatchers.Main) {
                    isLiveConnected = connected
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
