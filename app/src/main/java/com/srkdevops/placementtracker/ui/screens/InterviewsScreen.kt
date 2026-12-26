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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srkdevops.placementtracker.ui.components.CompanyBadge
import com.srkdevops.placementtracker.ui.components.EmptyStateCard
import com.srkdevops.placementtracker.ui.components.FeedbackDot
import com.srkdevops.placementtracker.ui.components.LabeledDropdownField
import com.srkdevops.placementtracker.ui.components.PageHeader
import com.srkdevops.placementtracker.ui.components.PlacementBottomNavFooter
import com.srkdevops.placementtracker.ui.components.StatusPill
import com.srkdevops.placementtracker.ui.model.BottomNavTab
import com.srkdevops.placementtracker.ui.model.InterviewItem
import com.srkdevops.placementtracker.ui.model.InterviewStatus
import com.srkdevops.placementtracker.ui.model.PlacementAppState
import com.srkdevops.placementtracker.ui.model.UserRole
import com.srkdevops.placementtracker.ui.theme.AppBackground
import com.srkdevops.placementtracker.ui.theme.CardBorder
import com.srkdevops.placementtracker.ui.theme.CardWhite
import com.srkdevops.placementtracker.ui.theme.IndigoPrimary
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun InterviewsScreen(
    state: PlacementAppState,
    onBackClick: () -> Unit,
    onTabSelected: (BottomNavTab) -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isCoordinator = state.currentUser?.role == UserRole.COORDINATOR
    val filterTabs = listOf("All", "Scheduled", "Completed", "Feedback", "Selected")
    var selectedFilter by remember { mutableStateOf("All") }
    var editingInterview by remember { mutableStateOf<InterviewItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredInterviews = state.interviews.filter { item ->
        when (selectedFilter) {
            "Scheduled" -> item.status == InterviewStatus.SCHEDULED
            "Completed" -> item.status == InterviewStatus.COMPLETED
            "Feedback" -> item.status == InterviewStatus.FEEDBACK_PENDING
            "Selected" -> item.status == InterviewStatus.SELECTED
            else -> true
        }
    }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            PageHeader(
                title = "Interviews (${state.interviews.size})",
                onBackClick = onBackClick,
                actionLabel = if (isCoordinator) "Add" else null,
                onActionClick = if (isCoordinator) {
                    {
                        if (state.students.isEmpty()) {
                            onMessage("Add a student first before scheduling an interview.")
                        } else {
                            showAddDialog = true
                        }
                    }
                } else null
            )
        },
        bottomBar = {
            PlacementBottomNavFooter(
                selectedTab = BottomNavTab.INTERVIEWS,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(color = CardWhite) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        filterTabs.forEach { tab ->
                            val isSelected = selectedFilter == tab
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedFilter = tab }
                                    .padding(top = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = tab,
                                    color = if (isSelected) IndigoPrimary else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.8f)
                                        .height(2.5.dp)
                                        .background(if (isSelected) IndigoPrimary else CardWhite)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = CardBorder)
                }
            }

            if (filteredInterviews.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "No interviews in $selectedFilter",
                        subtitle = "Tap + Add to schedule an interview for a student."
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredInterviews, key = { it.id }) { interview ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 92.dp)
                                .then(if (isCoordinator) Modifier.clickable { editingInterview = interview } else Modifier),
                            shape = RoundedCornerShape(16.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, CardBorder),
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompanyBadge(companyName = interview.companyName, size = 48.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            FeedbackDot(feedback = interview.feedback, size = 8.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = interview.companyName,
                                                color = TextPrimary,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        StatusPill(status = interview.status)
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${interview.studentName} • ${interview.roleTitle}",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = interview.dateTime,
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (interview.feedback.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Feedback: ${interview.feedback}",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                if (isCoordinator) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Interview",
                                        tint = IndigoPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingInterview != null) {
        val current = editingInterview
        val studentOptions = state.students.map { it.name }
        var selectedStudentName by remember {
            mutableStateOf(
                current?.studentName ?: studentOptions.firstOrNull().orEmpty()
            )
        }
        var company by remember { mutableStateOf(current?.companyName ?: "") }
        var role by remember { mutableStateOf(current?.roleTitle ?: "") }
        var dateTime by remember { mutableStateOf(current?.dateTime ?: "") }
        var statusLabel by remember {
            mutableStateOf(current?.status?.label ?: InterviewStatus.SCHEDULED.label)
        }
        var feedback by remember { mutableStateOf(current?.feedback ?: "") }

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                editingInterview = null
            },
            containerColor = CardWhite,
            title = {
                Text(
                    text = if (current == null) "Schedule Interview" else "Modify Interview",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (studentOptions.isNotEmpty()) {
                        LabeledDropdownField(
                            label = "Student",
                            required = true,
                            selectedValue = selectedStudentName,
                            options = studentOptions,
                            onOptionSelected = { selectedStudentName = it }
                        )
                    }
                    OutlinedTextField(
                        value = company,
                        onValueChange = { company = it },
                        label = { Text("Company Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        label = { Text("Role Title *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dateTime,
                        onValueChange = { dateTime = it },
                        label = { Text("Date & Time *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LabeledDropdownField(
                        label = "Status",
                        required = true,
                        selectedValue = statusLabel,
                        options = InterviewStatus.entries.map { it.label },
                        onOptionSelected = { statusLabel = it }
                    )
                    OutlinedTextField(
                        value = feedback,
                        onValueChange = { feedback = it },
                        label = { Text("Feedback / Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val stu = state.students.find { it.name == selectedStudentName }
                        val status = InterviewStatus.entries.firstOrNull { it.label == statusLabel } ?: InterviewStatus.SCHEDULED
                        if (stu != null && company.trim().length >= 2 && role.trim().length >= 2 && dateTime.trim().length >= 3) {
                            scope.launch {
                                runCatching {
                                    state.saveInterview(
                                        interviewId = current?.id,
                                        studentId = stu.id,
                                        companyName = company,
                                        roleTitle = role,
                                        interviewDateTime = dateTime,
                                        status = status,
                                        feedback = feedback
                                    )
                                }.onSuccess {
                                    showAddDialog = false
                                    editingInterview = null
                                    onMessage(if (current == null) "Interview scheduled" else "Interview updated")
                                }.onFailure {
                                    onMessage(it.message ?: "Failed to save interview")
                                }
                            }
                        } else {
                            onMessage("Please fill all required fields.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddDialog = false
                        editingInterview = null
                    }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
