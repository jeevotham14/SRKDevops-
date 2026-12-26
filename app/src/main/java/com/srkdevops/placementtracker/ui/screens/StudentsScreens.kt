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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srkdevops.placementtracker.ui.components.EmptyStateCard
import com.srkdevops.placementtracker.ui.components.FeedbackDot
import com.srkdevops.placementtracker.ui.components.InitialAvatar
import com.srkdevops.placementtracker.ui.components.LabeledDropdownField
import com.srkdevops.placementtracker.ui.components.PageHeader
import com.srkdevops.placementtracker.ui.components.PlacementBottomNavFooter
import com.srkdevops.placementtracker.ui.components.SearchInputField
import com.srkdevops.placementtracker.ui.model.ActivityKind
import com.srkdevops.placementtracker.ui.model.BottomNavTab
import com.srkdevops.placementtracker.ui.model.CompanyFeedbackEntry
import com.srkdevops.placementtracker.ui.model.PlacementAppState
import com.srkdevops.placementtracker.ui.model.Student
import com.srkdevops.placementtracker.ui.model.UserRole
import com.srkdevops.placementtracker.ui.theme.AppBackground
import com.srkdevops.placementtracker.ui.theme.BlueAccent
import com.srkdevops.placementtracker.ui.theme.BlueSoft
import com.srkdevops.placementtracker.ui.theme.CardBorder
import com.srkdevops.placementtracker.ui.theme.CardWhite
import com.srkdevops.placementtracker.ui.theme.GreenAccent
import com.srkdevops.placementtracker.ui.theme.GreenSoft
import com.srkdevops.placementtracker.ui.theme.IndigoPrimary
import com.srkdevops.placementtracker.ui.theme.OrangeAccent
import com.srkdevops.placementtracker.ui.theme.OrangeSoft
import com.srkdevops.placementtracker.ui.theme.PurpleAccent
import com.srkdevops.placementtracker.ui.theme.PurpleSoft
import com.srkdevops.placementtracker.ui.theme.RedAccent
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun StudentsScreen(
    state: PlacementAppState,
    onBackClick: () -> Unit,
    onTabSelected: (BottomNavTab) -> Unit,
    onStudentClick: (Long) -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isCoordinator = state.currentUser?.role == UserRole.COORDINATOR
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredStudents = state.students.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
            it.managedByName.contains(searchQuery, ignoreCase = true) ||
            it.track.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            PageHeader(
                title = "Students (${state.students.size})",
                onBackClick = onBackClick,
                actionLabel = if (isCoordinator) "Add" else null,
                onActionClick = if (isCoordinator) { { showAddDialog = true } } else null
            )
        },
        bottomBar = {
            PlacementBottomNavFooter(
                selectedTab = BottomNavTab.STUDENTS,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            SearchInputField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search student..."
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (filteredStudents.isEmpty()) {
                EmptyStateCard(
                    title = "No students found",
                    subtitle = "Tap + Add in the top right to create a student profile."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredStudents, key = { it.id }) { student ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 86.dp)
                                .clickable { onStudentClick(student.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, CardBorder),
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InitialAvatar(
                                    initials = student.initial,
                                    bgColor = student.avatarBg,
                                    textColor = student.avatarTextColor,
                                    size = 46.dp,
                                    fontSizeSp = 18
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student.name,
                                        color = TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${student.track} • Managed by: ${student.managedByName}",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${student.callsCount} Calls  •  ${student.interviewsCount} Interviews",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        StudentEditorDialog(
            state = state,
            existing = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, track, email, phone, _, coordId ->
                scope.launch {
                    runCatching {
                        state.createStudent(name, track, email, phone, coordId)
                    }.onSuccess {
                        showAddDialog = false
                        onMessage("$name saved")
                    }.onFailure {
                        onMessage(it.message ?: "Failed to save student")
                    }
                }
            }
        )
    }
}

@Composable
fun StudentDetailScreen(
    state: PlacementAppState,
    studentId: Long,
    onBackClick: () -> Unit,
    onLogCallClick: (studentId: Long) -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isCoordinator = state.currentUser?.role == UserRole.COORDINATOR
    val student = state.students.find { it.id == studentId }
    if (student == null) {
        Scaffold(
            containerColor = AppBackground,
            topBar = { PageHeader(title = "Student", onBackClick = onBackClick) }
        ) { pad ->
            Box(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
                EmptyStateCard(title = "Student not found", subtitle = "This student may have been removed.")
            }
        }
        return
    }

    var selectedSegment by remember { mutableStateOf("Overview") }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var editingCompanyEntry by remember { mutableStateOf<CompanyFeedbackEntry?>(null) }

    val segments = listOf("Overview", "Calls", "Interviews", "Feedback")
    val allActivities = state.activitiesForStudent(student.id)
    val studentActivities = when (selectedSegment) {
        "Calls" -> allActivities.filter { it.kind == ActivityKind.CALL }
        "Interviews" -> allActivities.filter { it.kind == ActivityKind.INTERVIEW }
        "Feedback" -> allActivities.filter { it.notes.isNotBlank() }
        else -> allActivities
    }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            PageHeader(
                title = student.name,
                onBackClick = onBackClick,
                showOverflowMenu = isCoordinator,
                onOverflowClick = { if (isCoordinator) showEditDialog = true }
            )
        },
        floatingActionButton = {
            if (isCoordinator) {
                FloatingActionButton(
                    onClick = { onLogCallClick(student.id) },
                    shape = CircleShape,
                    containerColor = IndigoPrimary,
                    contentColor = CardWhite
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Company Call")
                }
            }
        },
        bottomBar = {
            if (isCoordinator) {
                Surface(color = CardWhite, shadowElevation = 6.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, IndigoPrimary),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit", color = IndigoPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { onLogCallClick(student.id) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary, contentColor = CardWhite),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log Company Call", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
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
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InitialAvatar(
                            initials = student.initial,
                            bgColor = student.avatarBg,
                            textColor = student.avatarTextColor,
                            size = 56.dp,
                            fontSizeSp = 22
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = student.name,
                                color = TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = student.track, color = TextSecondary, fontSize = 13.sp)
                            Text(
                                text = "Managed by: ${student.managedByName}",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            if (student.phone.isNotBlank() || student.email.isNotBlank()) {
                                Text(
                                    text = listOf(student.phone, student.email).filter { it.isNotBlank() }.joinToString(" • "),
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            if (student.sharedDate.isNotBlank()) {
                                Text(
                                    text = "Shared: ${student.sharedDate}",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        if (isCoordinator) {
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RedAccent)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatCard(student.callsCount.toString(), "Calls", Icons.Default.Phone, BlueSoft, BlueAccent, Modifier.weight(1f))
                    MiniStatCard(student.interviewsCount.toString(), "Interviews", Icons.Default.CalendarMonth, PurpleSoft, PurpleAccent, Modifier.weight(1f))
                    MiniStatCard(student.pendingCount.toString(), "Pending", Icons.Default.Schedule, OrangeSoft, OrangeAccent, Modifier.weight(1f))
                    MiniStatCard(student.selectedCount.toString(), "Selected", Icons.Default.CheckCircle, GreenSoft, GreenAccent, Modifier.weight(1f))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    segments.forEach { tab ->
                        val selected = selectedSegment == tab
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedSegment = tab },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) IndigoPrimary else CardWhite,
                            border = BorderStroke(1.dp, if (selected) IndigoPrimary else CardBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab,
                                    color = if (selected) CardWhite else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Activity",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (studentActivities.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No $selectedSegment items yet",
                        subtitle = "Log a company call or schedule an interview to track updates here."
                    )
                }
            } else {
                items(studentActivities, key = { it.id }) { activity ->
                    val isCall = activity.kind == ActivityKind.CALL
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCall) GreenSoft else PurpleSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCall) Icons.Default.Phone else Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (isCall) GreenAccent else PurpleAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FeedbackDot(feedback = activity.notes, size = 8.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${activity.companyName} – ${if (isCall) "Call" else "Interview"}",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (activity.status != null) {
                                        Text(
                                            text = activity.status.label,
                                            color = IndigoPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = "${activity.roleTitle} • ${activity.timestamp}",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = if (activity.notes.isBlank()) {
                                        "Feedback: Not added yet"
                                    } else {
                                        "Feedback: ${activity.notes}"
                                    },
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            if (isCoordinator) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    modifier = Modifier.clickable {
                                        editingCompanyEntry = CompanyFeedbackEntry(
                                            kind = activity.kind,
                                            sourceId = activity.sourceId,
                                            companyName = activity.companyName,
                                            roleTitle = activity.roleTitle,
                                            dateTime = activity.timestamp,
                                            statusLabel = activity.status?.label ?: "Call Logged",
                                            feedback = activity.notes
                                        )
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

    editingCompanyEntry?.let { entry ->
        EditCompanyFeedbackDialog(
            state = state,
            studentId = student.id,
            entry = entry,
            onDismiss = { editingCompanyEntry = null },
            onSaved = { msg ->
                editingCompanyEntry = null
                onMessage(msg)
            },
            onError = { err -> onMessage(err) }
        )
    }

    if (showEditDialog) {
        StudentEditorDialog(
            state = state,
            existing = student,
            onDismiss = { showEditDialog = false },
            onSave = { name, track, email, phone, status, _ ->
                scope.launch {
                    runCatching {
                        state.updateStudent(student.id, name, track, email, phone, status)
                    }.onSuccess {
                        showEditDialog = false
                        onMessage("Student updated")
                    }.onFailure {
                        onMessage(it.message ?: "Failed to update student")
                    }
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CardWhite,
            title = { Text("Delete ${student.name}?", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = { Text("This removes the student and their linked calls & interviews.", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            runCatching { state.deleteStudent(student.id) }
                                .onSuccess {
                                    showDeleteConfirm = false
                                    onMessage("Student deleted")
                                    onBackClick()
                                }
                                .onFailure { onMessage(it.message ?: "Delete failed") }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedAccent)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StudentEditorDialog(
    state: PlacementAppState,
    existing: Student?,
    onDismiss: () -> Unit,
    onSave: (name: String, track: String, email: String, phone: String, status: String, coordinatorId: Long?) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var track by remember { mutableStateOf(existing?.track ?: "DevOps Trainee") }
    var email by remember { mutableStateOf(existing?.email ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var status by remember { mutableStateOf(existing?.placementStatus ?: "ACTIVE") }

    val coordinators = state.adminDashboard.coordinatorPerformance
    var selectedCoordName by remember {
        mutableStateOf(coordinators.firstOrNull()?.name ?: state.currentUser?.name.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = {
            Text(
                text = if (existing == null) "Add Student" else "Modify Student",
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = track,
                    onValueChange = { track = it },
                    label = { Text("Track / Specialization") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (existing != null) {
                    LabeledDropdownField(
                        label = "Placement Status",
                        required = false,
                        selectedValue = status,
                        options = listOf("ACTIVE", "PLACED", "ON_HOLD"),
                        onOptionSelected = { status = it }
                    )
                } else if (state.currentUser?.role == UserRole.ADMIN && coordinators.isNotEmpty()) {
                    LabeledDropdownField(
                        label = "Assign Coordinator",
                        required = false,
                        selectedValue = selectedCoordName,
                        options = coordinators.map { it.name },
                        onOptionSelected = { selectedCoordName = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 2) {
                        val coordId = coordinators.firstOrNull { it.name == selectedCoordName }?.id
                        onSave(name, track, email, phone, status, coordId)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun MiniStatCard(
    value: String,
    label: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(94.dp),
        shape = RoundedCornerShape(12.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = value, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(text = label, color = TextSecondary, fontSize = 11.sp, maxLines = 1)
        }
    }
}
