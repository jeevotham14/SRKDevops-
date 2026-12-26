package com.srkdevops.placementtracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srkdevops.placementtracker.ui.components.DashboardHeader
import com.srkdevops.placementtracker.ui.components.EmptyStateCard
import com.srkdevops.placementtracker.ui.components.FeedbackDot
import com.srkdevops.placementtracker.ui.components.KpiStatCard
import com.srkdevops.placementtracker.ui.components.LabeledDropdownField
import com.srkdevops.placementtracker.ui.components.PlacementBottomNavFooter
import com.srkdevops.placementtracker.ui.model.ActivityKind
import com.srkdevops.placementtracker.ui.model.BottomNavTab
import com.srkdevops.placementtracker.ui.model.CompanyFeedbackEntry
import com.srkdevops.placementtracker.ui.model.InterviewStatus
import com.srkdevops.placementtracker.ui.model.PlacementAppState
import com.srkdevops.placementtracker.ui.model.UserRole
import com.srkdevops.placementtracker.ui.theme.AppBackground
import com.srkdevops.placementtracker.ui.theme.BlueAccent
import com.srkdevops.placementtracker.ui.theme.BlueSoft
import com.srkdevops.placementtracker.ui.theme.CardBorder
import com.srkdevops.placementtracker.ui.theme.CardWhite
import com.srkdevops.placementtracker.ui.theme.DividerLight
import com.srkdevops.placementtracker.ui.theme.GreenAccent
import com.srkdevops.placementtracker.ui.theme.GreenSoft
import com.srkdevops.placementtracker.ui.theme.IndigoPrimary
import com.srkdevops.placementtracker.ui.theme.InputBackground
import com.srkdevops.placementtracker.ui.theme.LavenderInfoBg
import com.srkdevops.placementtracker.ui.theme.OnlineDotGreen
import com.srkdevops.placementtracker.ui.theme.OrangeAccent
import com.srkdevops.placementtracker.ui.theme.OrangeSoft
import com.srkdevops.placementtracker.ui.theme.PurpleAccent
import com.srkdevops.placementtracker.ui.theme.PurpleSoft
import com.srkdevops.placementtracker.ui.theme.RedAccent
import com.srkdevops.placementtracker.ui.theme.RedSoft
import com.srkdevops.placementtracker.ui.theme.TextMuted
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * Coordinator Dashboard: accessible by both Coordinator and Admin (Admin can switch between Admin & Coordinator views).
 * Allows editing student details, interview dates, and per-company feedback directly.
 */
@Composable
fun CoordinatorDashboardScreen(
    state: PlacementAppState,
    onMenuClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onTabSelected: (BottomNavTab) -> Unit,
    onStudentClick: (Long) -> Unit,
    onViewAllStudents: () -> Unit,
    onMessage: (String) -> Unit = {},
    onSwitchToAdminDashboard: (() -> Unit)? = null
) {
    val user = state.currentUser
    val dash = state.coordinatorDashboard
    var editingCompanyTarget by remember { mutableStateOf<Pair<Long, CompanyFeedbackEntry>?>(null) }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            DashboardHeader(
                title = "SRK DevOps Team",
                subtitle = "Coordinator Dashboard",
                isAdmin = false,
                isLiveConnected = state.isLiveConnected,
                onMenuClick = onMenuClick,
                onNotificationClick = onNotificationClick
            )
        },
        bottomBar = {
            PlacementBottomNavFooter(
                selectedTab = BottomNavTab.HOME,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hi, ${user?.name ?: "Member"} 👋",
                            color = TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (user?.role == UserRole.ADMIN) {
                                "Admin (Coordinator View • Read Only)"
                            } else if (!user?.adminName.isNullOrBlank()) {
                                "Coordinator • Admin: ${user?.adminName}"
                            } else {
                                "Coordinator"
                            },
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }

                    if (onSwitchToAdminDashboard != null) {
                        Surface(
                            modifier = Modifier.clickable(onClick = onSwitchToAdminDashboard),
                            shape = RoundedCornerShape(10.dp),
                            color = PurpleSoft,
                            border = BorderStroke(1.dp, IndigoPrimary)
                        ) {
                            Text(
                                text = "Admin View →",
                                color = IndigoPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        val todayPill = remember {
                            SimpleDateFormat("EEE, dd MMM yyyy", Locale.ENGLISH).format(Date())
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text(
                                text = todayPill,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiStatCard(
                            title = "Assigned\nStudents",
                            value = dash.assignedStudents.toString(),
                            icon = Icons.Default.Groups,
                            iconBg = BlueSoft,
                            iconTint = BlueAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { onTabSelected(BottomNavTab.STUDENTS) }
                        )
                        KpiStatCard(
                            title = "Company\nCalls Today",
                            value = dash.companyCalls.toString(),
                            icon = Icons.Default.Phone,
                            iconBg = GreenSoft,
                            iconTint = GreenAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { onTabSelected(BottomNavTab.CALLS) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiStatCard(
                            title = "Interviews\nToday",
                            value = dash.interviewsCount.toString(),
                            icon = Icons.Default.CalendarMonth,
                            iconBg = PurpleSoft,
                            iconTint = PurpleAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { onTabSelected(BottomNavTab.INTERVIEWS) }
                        )
                        KpiStatCard(
                            title = "Feedback\nReceived",
                            value = dash.feedbackReceived.toString(),
                            icon = Icons.Default.ChatBubbleOutline,
                            iconBg = OrangeSoft,
                            iconTint = OrangeAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { onTabSelected(BottomNavTab.INTERVIEWS) }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Student Updates & Company Feedback",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "View All →",
                        color = IndigoPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onViewAllStudents)
                    )
                }
            }

            if (dash.updates.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No student updates yet",
                        subtitle = "Open the Students tab and tap + Add to register your first student."
                    )
                }
            } else {
                items(dash.updates, key = { it.id }) { student ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onStudentClick(student.id) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FeedbackDot(
                                    feedback = student.companies.firstOrNull()?.feedback.orEmpty()
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student.name,
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${student.track} • ${student.callsCount} Calls Today • ${student.interviewsCount} Interviews Today",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                    if (student.sharedDate.isNotBlank()) {
                                        Text(
                                            text = "Updated: ${student.sharedDate}",
                                            color = TextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open Student",
                                    tint = TextSecondary
                                )
                            }

                            if (student.companies.isNotEmpty()) {
                                HorizontalDivider(color = DividerLight)
                                student.companies.forEach { company ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = InputBackground,
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    FeedbackDot(feedback = company.feedback, size = 8.dp)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = company.companyName,
                                                        color = TextPrimary,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "• ${company.statusLabel}",
                                                        color = IndigoPrimary,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                Text(
                                                    text = "${company.roleTitle} • ${company.dateTime}",
                                                    color = TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                                Text(
                                                    text = if (company.feedback.isBlank()) {
                                                        "Feedback: Not added yet"
                                                    } else {
                                                        "Feedback: ${company.feedback}"
                                                    },
                                                    color = if (company.feedback.isBlank()) TextMuted else TextPrimary,
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.padding(top = 2.dp)
                                                )
                                            }
                                            if (user?.role == UserRole.COORDINATOR) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Surface(
                                                    modifier = Modifier.clickable {
                                                        editingCompanyTarget = student.id to company
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = PurpleSoft,
                                                    border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.35f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Edit,
                                                            contentDescription = "Edit Feedback",
                                                            tint = IndigoPrimary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "Edit",
                                                            color = IndigoPrimary,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingCompanyTarget?.let { (studentId, entry) ->
        EditCompanyFeedbackDialog(
            state = state,
            studentId = studentId,
            entry = entry,
            onDismiss = { editingCompanyTarget = null },
            onSaved = { msg ->
                editingCompanyTarget = null
                onMessage(msg)
            },
            onError = { err -> onMessage(err) }
        )
    }
}

/**
 * Shared dialog to edit company feedback, date/time, and status for a specific company call or interview.
 */
@Composable
fun EditCompanyFeedbackDialog(
    state: PlacementAppState,
    studentId: Long,
    entry: CompanyFeedbackEntry,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit,
    onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val matchingCall = if (entry.kind == ActivityKind.CALL) {
        state.companyCalls.find { it.id == entry.sourceId }
    } else null
    val matchingInterview = if (entry.kind == ActivityKind.INTERVIEW) {
        state.interviews.find { it.id == entry.sourceId }
    } else null

    var companyName by remember { mutableStateOf(entry.companyName) }
    var roleTitle by remember { mutableStateOf(matchingInterview?.roleTitle ?: entry.roleTitle) }
    var dateTime by remember { mutableStateOf(entry.dateTime) }
    var statusLabel by remember {
        mutableStateOf(matchingInterview?.status?.label ?: InterviewStatus.SCHEDULED.label)
    }
    var feedback by remember { mutableStateOf(entry.feedback) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = {
            Text(
                text = "Edit ${entry.companyName} Feedback",
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text("Company Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (entry.kind == ActivityKind.INTERVIEW) {
                    OutlinedTextField(
                        value = roleTitle,
                        onValueChange = { roleTitle = it },
                        label = { Text("Role Title *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LabeledDropdownField(
                        label = "Interview Status",
                        required = true,
                        selectedValue = statusLabel,
                        options = InterviewStatus.entries.map { it.label },
                        onOptionSelected = { statusLabel = it }
                    )
                }
                OutlinedTextField(
                    value = dateTime,
                    onValueChange = { dateTime = it },
                    label = {
                        Text(if (entry.kind == ActivityKind.INTERVIEW) "Interview Date & Time *" else "Call Date & Time *")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = feedback,
                    onValueChange = { feedback = it },
                    label = { Text("Company Feedback / Remarks") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !saving,
                onClick = {
                    if (companyName.trim().length < 2 || dateTime.trim().length < 3) {
                        onError("Please enter valid company name and date/time.")
                        return@Button
                    }
                    saving = true
                    scope.launch {
                        runCatching {
                            if (entry.kind == ActivityKind.INTERVIEW) {
                                val st = InterviewStatus.entries.firstOrNull { it.label == statusLabel }
                                    ?: InterviewStatus.SCHEDULED
                                state.saveInterview(
                                    interviewId = entry.sourceId,
                                    studentId = studentId,
                                    companyName = companyName,
                                    roleTitle = roleTitle.ifBlank { "DevOps Engineer" },
                                    interviewDateTime = dateTime,
                                    status = st,
                                    feedback = feedback
                                )
                            } else {
                                state.saveCompanyCall(
                                    callId = entry.sourceId,
                                    studentId = studentId,
                                    companyName = companyName,
                                    hrName = matchingCall?.hrName ?: entry.roleTitle.removePrefix("HR: ").ifBlank { "HR" },
                                    hrPhone = matchingCall?.hrPhone ?: "9999999999",
                                    hrEmail = matchingCall?.hrEmail ?: "",
                                    callDateTime = dateTime,
                                    remarks = feedback
                                )
                            }
                        }.onSuccess {
                            saving = false
                            onSaved("${companyName.trim()} feedback updated")
                        }.onFailure {
                            saving = false
                            onError(it.message ?: "Failed to update feedback")
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
            ) {
                Text(if (saving) "Saving..." else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

/**
 * Admin Dashboard: strictly available to ADMIN accounts only.
 * Displays Admin Invite Code, KPIs, Coordinator Performance table, AND detailed Coordinator Placement Details:
 * - Coordinator name
 * - Student details with date of shared information
 * - Number of interview calls
 * - Company name along with feedback
 */
@Composable
fun AdminDashboardScreen(
    state: PlacementAppState,
    onMenuClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onTabSelected: (BottomNavTab) -> Unit,
    onSwitchToCoordinatorView: () -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    val adminDash = state.adminDashboard
    val user = state.currentUser
    val clipboard = LocalClipboardManager.current
    val adminCode = adminDash.adminCode.ifBlank { user?.adminCode.orEmpty() }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            DashboardHeader(
                title = "SRK DevOps Team",
                subtitle = "Admin Dashboard",
                isAdmin = true,
                isLiveConnected = state.isLiveConnected,
                onMenuClick = onMenuClick,
                onNotificationClick = onNotificationClick
            )
        },
        bottomBar = {
            PlacementBottomNavFooter(
                selectedTab = BottomNavTab.HOME,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hi, ${user?.name ?: "Admin"}",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Admin Console",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Surface(
                        modifier = Modifier.clickable(onClick = onSwitchToCoordinatorView),
                        shape = RoundedCornerShape(10.dp),
                        color = PurpleSoft,
                        border = BorderStroke(1.dp, IndigoPrimary)
                    ) {
                        Text(
                            text = "Coordinator View →",
                            color = IndigoPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (adminCode.isNotBlank()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                clipboard.setText(AnnotatedString(adminCode))
                                onFeedbackMessage("Admin Code $adminCode copied")
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = LavenderInfoBg,
                        border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Team Admin Code: $adminCode",
                                    color = IndigoPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Share this code (or your email) with Coordinators to register under you.",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Admin Code",
                                tint = IndigoPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiStatCard(
                            title = "Total\nStudents",
                            value = adminDash.totalStudents.toString(),
                            icon = Icons.Default.Groups,
                            iconBg = BlueSoft,
                            iconTint = BlueAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { onTabSelected(BottomNavTab.STUDENTS) }
                        )
                        KpiStatCard(
                            title = "Active\nCoordinators",
                            value = adminDash.coordinatorsCount.toString(),
                            icon = Icons.Default.Person,
                            iconBg = PurpleSoft,
                            iconTint = PurpleAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiStatCard(
                            title = "Company\nCalls Today",
                            value = adminDash.companyCalls.toString(),
                            icon = Icons.Default.Phone,
                            iconBg = GreenSoft,
                            iconTint = GreenAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { onTabSelected(BottomNavTab.CALLS) }
                        )
                        KpiStatCard(
                            title = "Interviews\nToday",
                            value = adminDash.interviewsCount.toString(),
                            icon = Icons.Default.CalendarMonth,
                            iconBg = OrangeSoft,
                            iconTint = OrangeAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { onTabSelected(BottomNavTab.INTERVIEWS) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiStatCard(
                            title = "Selected\nCandidates",
                            value = adminDash.selectedCount.toString(),
                            icon = Icons.Default.CheckCircle,
                            iconBg = GreenSoft,
                            iconTint = GreenAccent,
                            modifier = Modifier.weight(1f)
                        )
                        KpiStatCard(
                            title = "Feedback\nPending",
                            value = adminDash.feedbackPending.toString(),
                            icon = Icons.Default.Feedback,
                            iconBg = RedSoft,
                            iconTint = RedAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { onTabSelected(BottomNavTab.INTERVIEWS) }
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Coordinator Performance",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (adminDash.coordinatorPerformance.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Coordinators linked yet",
                        subtitle = "Share Admin Code $adminCode so Coordinators can register and link to your dashboard."
                    )
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Coordinator",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1.7f)
                                )
                                Text(
                                    text = "Students",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Calls",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Interviews",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(18.dp))
                            }

                            HorizontalDivider(color = DividerLight)

                            adminDash.coordinatorPerformance.forEachIndexed { index, row ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onFeedbackMessage("${row.name} • ${row.email} • ${row.phone}")
                                        }
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = row.name,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1.7f)
                                    )
                                    Text(
                                        text = row.studentsCount.toString(),
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = row.callsCount.toString(),
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = row.interviewsCount.toString(),
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (index < adminDash.coordinatorPerformance.lastIndex) {
                                    HorizontalDivider(
                                        color = DividerLight,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Coordinator Placement Details",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (adminDash.coordinatorDetails.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No placement details shared yet",
                        subtitle = "Student details, interview call counts, and company feedback shared by coordinators appear here live."
                    )
                }
            } else {
                items(
                    adminDash.coordinatorDetails,
                    key = { it.coordinatorId ?: -1L }
                ) { detail ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Coordinator: ${detail.coordinatorName}",
                                        color = IndigoPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (detail.coordinatorEmail.isNotBlank() || detail.coordinatorPhone.isNotBlank()) {
                                        Text(
                                            text = listOf(detail.coordinatorEmail, detail.coordinatorPhone)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" • "),
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PurpleSoft
                                ) {
                                    Text(
                                        text = "${detail.students.size} Students",
                                        color = IndigoPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (detail.students.isEmpty()) {
                                Text(
                                    text = "No students shared by this coordinator yet.",
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                            } else {
                                detail.students.forEach { stu ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = InputBackground,
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = stu.name,
                                                        color = TextPrimary,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    val contactMeta = listOf(stu.track, stu.phone, stu.email)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" • ")
                                                    Text(
                                                        text = contactMeta,
                                                        color = TextSecondary,
                                                        fontSize = 11.sp
                                                    )
                                                    Text(
                                                        text = "Shared: ${stu.sharedDate.ifBlank { "Recently" }}",
                                                        color = TextMuted,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = BlueSoft
                                                ) {
                                                    Text(
                                                        text = "${stu.callsCount} Calls • ${stu.interviewsCount} Interviews",
                                                        color = BlueAccent,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }

                                            if (stu.companies.isEmpty()) {
                                                Text(
                                                    text = "No company calls or interviews recorded yet.",
                                                    color = TextMuted,
                                                    fontSize = 11.sp
                                                )
                                            } else {
                                                HorizontalDivider(color = DividerLight)
                                                stu.companies.forEach { comp ->
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = CardWhite,
                                                        border = BorderStroke(1.dp, CardBorder)
                                                    ) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                                    FeedbackDot(feedback = comp.feedback, size = 9.dp)
                                                                    Spacer(modifier = Modifier.width(7.dp))
                                                                    Text(
                                                                        text = comp.companyName,
                                                                        color = TextPrimary,
                                                                        fontSize = 13.sp,
                                                                        fontWeight = FontWeight.Bold
                                                                    )
                                                                }
                                                                Text(
                                                                    text = comp.statusLabel,
                                                                    color = IndigoPrimary,
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                            }
                                                            Text(
                                                                text = "${comp.roleTitle} • ${comp.dateTime}",
                                                                color = TextSecondary,
                                                                fontSize = 11.sp
                                                            )
                                                            Spacer(modifier = Modifier.height(3.dp))
                                                            Text(
                                                                text = if (comp.feedback.isBlank()) {
                                                                    "Feedback: Pending"
                                                                } else {
                                                                    "Feedback: ${comp.feedback}"
                                                                },
                                                                color = if (comp.feedback.isBlank()) OrangeAccent else TextPrimary,
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
