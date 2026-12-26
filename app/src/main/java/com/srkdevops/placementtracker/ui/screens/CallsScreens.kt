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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srkdevops.placementtracker.ui.components.CompanyBadge
import com.srkdevops.placementtracker.ui.components.EmptyStateCard
import com.srkdevops.placementtracker.ui.components.FeedbackDot
import com.srkdevops.placementtracker.ui.components.LabeledDropdownField
import com.srkdevops.placementtracker.ui.components.LabeledFormField
import com.srkdevops.placementtracker.ui.components.PageHeader
import com.srkdevops.placementtracker.ui.components.PlacementBottomNavFooter
import com.srkdevops.placementtracker.ui.components.PrimaryActionFooter
import com.srkdevops.placementtracker.ui.components.SearchInputField
import com.srkdevops.placementtracker.ui.model.BottomNavTab
import com.srkdevops.placementtracker.ui.model.PlacementAppState
import com.srkdevops.placementtracker.ui.model.UserRole
import com.srkdevops.placementtracker.ui.theme.AppBackground
import com.srkdevops.placementtracker.ui.theme.CardBorder
import com.srkdevops.placementtracker.ui.theme.CardWhite
import com.srkdevops.placementtracker.ui.theme.GreenAccent
import com.srkdevops.placementtracker.ui.theme.GreenSoft
import com.srkdevops.placementtracker.ui.theme.IndigoPrimary
import com.srkdevops.placementtracker.ui.theme.LavenderInfoBg
import com.srkdevops.placementtracker.ui.theme.RedAccent
import com.srkdevops.placementtracker.ui.theme.RedSoft
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun CompanyCallsScreen(
    state: PlacementAppState,
    onBackClick: () -> Unit,
    onTabSelected: (BottomNavTab) -> Unit,
    onAddCallClick: () -> Unit,
    onEditCallClick: (Long) -> Unit
) {
    val isCoordinator = state.currentUser?.role == UserRole.COORDINATOR
    var searchQuery by remember { mutableStateOf("") }
    val filteredCalls = state.companyCalls.filter {
        it.companyName.contains(searchQuery, ignoreCase = true) ||
            it.studentName.contains(searchQuery, ignoreCase = true) ||
            it.hrName.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            PageHeader(
                title = "Company Calls (${state.companyCalls.size})",
                onBackClick = onBackClick,
                actionLabel = if (isCoordinator) "Add" else null,
                onActionClick = if (isCoordinator) onAddCallClick else null
            )
        },
        bottomBar = {
            PlacementBottomNavFooter(
                selectedTab = BottomNavTab.CALLS,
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
                placeholder = "Search company, student, or HR..."
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (filteredCalls.isEmpty()) {
                EmptyStateCard(
                    title = "No company calls logged",
                    subtitle = if (state.students.isEmpty()) {
                        "Add a student first, then tap + Add to log HR company calls."
                    } else {
                        "Tap + Add in the top right to log a company call."
                    }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredCalls, key = { it.id }) { call ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 92.dp)
                                .then(if (isCoordinator) Modifier.clickable { onEditCallClick(call.id) } else Modifier),
                            shape = RoundedCornerShape(16.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, CardBorder),
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                CompanyBadge(companyName = call.companyName, size = 46.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            FeedbackDot(feedback = call.remarks, size = 8.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = call.companyName,
                                                color = TextPrimary,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(GreenSoft)
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Phone,
                                                        contentDescription = null,
                                                        tint = GreenAccent,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = call.studentName,
                                                        color = GreenAccent,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                            if (isCoordinator) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Edit",
                                                    tint = IndigoPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "HR: ${call.hrName} • ${call.hrPhone}",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "${call.dateTime} • By ${call.loggedByName}",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                    if (call.remarks.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = call.remarks,
                                            color = TextPrimary,
                                            fontSize = 13.sp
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

@Composable
fun AddEditCompanyCallScreen(
    state: PlacementAppState,
    editCallId: Long?,
    initialStudentId: Long?,
    onBackClick: () -> Unit,
    onSaved: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val existingCall = editCallId?.let { id -> state.companyCalls.find { it.id == id } }
    val students = state.students

    val defaultStudent = existingCall?.let { c -> students.find { it.id == c.studentId } }
        ?: initialStudentId?.let { sid -> students.find { it.id == sid } }
        ?: students.firstOrNull()

    val presentDateFormatted = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
    }
    val currentTimeFormatted = remember {
        SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
    }
    val existingParts = existingCall?.dateTime?.split(",")?.map { it.trim() }
    val lockedDatePart = if (existingCall != null && !existingParts.isNullOrEmpty()) {
        existingParts[0]
    } else {
        presentDateFormatted
    }
    var callTime by remember {
        mutableStateOf(
            if (existingCall != null && existingParts != null && existingParts.size > 1) {
                existingParts[1]
            } else {
                currentTimeFormatted
            }
        )
    }

    var selectedStudentName by remember { mutableStateOf(defaultStudent?.name ?: "") }
    var companyName by remember { mutableStateOf(existingCall?.companyName ?: "") }
    var hrName by remember { mutableStateOf(existingCall?.hrName ?: "") }
    var hrPhone by remember { mutableStateOf(existingCall?.hrPhone ?: "") }
    var hrEmail by remember { mutableStateOf(existingCall?.hrEmail ?: "") }
    var remarks by remember { mutableStateOf(existingCall?.remarks ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            PageHeader(
                title = if (existingCall == null) "Add Company Call" else "Edit Company Call",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            PrimaryActionFooter(
                buttonText = if (saving) "Saving..." else "Save",
                enabled = !saving && students.isNotEmpty(),
                onClick = {
                    val chosenStudent = students.find { it.name == selectedStudentName }
                    val cleanTime = callTime.trim().ifBlank { currentTimeFormatted }
                    val finalDateTime = "$lockedDatePart, $cleanTime"
                    when {
                        chosenStudent == null -> errorMsg = "Please add/select a student first."
                        companyName.trim().length < 2 -> errorMsg = "Enter a valid company name."
                        hrName.trim().length < 2 -> errorMsg = "Enter HR name."
                        hrPhone.replace(Regex("[\\s\\-()]"), "").length < 10 -> errorMsg = "Enter a valid 10+ digit HR phone number."
                        else -> {
                            errorMsg = null
                            saving = true
                            scope.launch {
                                runCatching {
                                    state.saveCompanyCall(
                                        callId = existingCall?.id,
                                        studentId = chosenStudent.id,
                                        companyName = companyName,
                                        hrName = hrName,
                                        hrPhone = hrPhone,
                                        hrEmail = hrEmail,
                                        callDateTime = finalDateTime,
                                        remarks = remarks
                                    )
                                }.onSuccess {
                                    saving = false
                                    onSaved(if (existingCall == null) "Company call saved" else "Company call updated")
                                }.onFailure {
                                    saving = false
                                    errorMsg = it.message ?: "Failed to save company call."
                                }
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (students.isEmpty()) {
                EmptyStateCard(
                    title = "No students available",
                    subtitle = "Create a student in the Students tab before logging a company call."
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LabeledDropdownField(
                            label = "Student",
                            required = true,
                            selectedValue = selectedStudentName,
                            options = students.map { it.name },
                            onOptionSelected = { selectedStudentName = it }
                        )

                        LabeledFormField(
                            label = "Company Name",
                            required = true,
                            value = companyName,
                            onValueChange = { companyName = it; errorMsg = null },
                            placeholder = "Enter company name"
                        )

                        LabeledFormField(
                            label = "HR Name",
                            required = true,
                            value = hrName,
                            onValueChange = { hrName = it; errorMsg = null },
                            placeholder = "Enter HR name"
                        )

                        LabeledFormField(
                            label = "HR Phone Number",
                            required = true,
                            value = hrPhone,
                            onValueChange = { hrPhone = it; errorMsg = null },
                            placeholder = "10-digit phone number",
                            keyboardType = KeyboardType.Phone
                        )

                        LabeledFormField(
                            label = "HR Email (Optional)",
                            required = false,
                            value = hrEmail,
                            onValueChange = { hrEmail = it; errorMsg = null },
                            placeholder = "hr@company.com",
                            keyboardType = KeyboardType.Email
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LavenderInfoBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = IndigoPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "HR details entered here will also automatically add/update in the HR Contacts section.",
                                    color = IndigoPrimary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                LabeledFormField(
                                    label = "Call Date (Today)",
                                    required = true,
                                    value = lockedDatePart,
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = Icons.Default.Lock
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                LabeledFormField(
                                    label = "Call Time",
                                    required = true,
                                    value = callTime,
                                    onValueChange = { callTime = it; errorMsg = null },
                                    placeholder = "e.g. 01:30 PM",
                                    trailingIcon = Icons.Default.CalendarMonth
                                )
                            }
                        }

                        LabeledFormField(
                            label = "Remarks / Discussion",
                            required = false,
                            value = remarks,
                            onValueChange = { remarks = it },
                            placeholder = "Discussion notes or next steps...",
                            singleLine = false,
                            minLines = 3
                        )

                        if (!errorMsg.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RedSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMsg.orEmpty(),
                                    color = RedAccent,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
