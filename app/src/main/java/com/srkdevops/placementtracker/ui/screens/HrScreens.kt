package com.srkdevops.placementtracker.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srkdevops.placementtracker.ui.components.CompanyBadge
import com.srkdevops.placementtracker.ui.components.EmptyStateCard
import com.srkdevops.placementtracker.ui.components.LabeledFormField
import com.srkdevops.placementtracker.ui.components.PageHeader
import com.srkdevops.placementtracker.ui.components.PlacementBottomNavFooter
import com.srkdevops.placementtracker.ui.components.PrimaryActionFooter
import com.srkdevops.placementtracker.ui.components.SearchInputField
import com.srkdevops.placementtracker.ui.model.BottomNavTab
import com.srkdevops.placementtracker.ui.model.PlacementAppState
import com.srkdevops.placementtracker.ui.theme.AppBackground
import com.srkdevops.placementtracker.ui.theme.BlueAccent
import com.srkdevops.placementtracker.ui.theme.BlueSoft
import com.srkdevops.placementtracker.ui.theme.CardBorder
import com.srkdevops.placementtracker.ui.theme.CardWhite
import com.srkdevops.placementtracker.ui.theme.IndigoPrimary
import com.srkdevops.placementtracker.ui.theme.LavenderInfoBg
import com.srkdevops.placementtracker.ui.theme.RedAccent
import com.srkdevops.placementtracker.ui.theme.RedSoft
import com.srkdevops.placementtracker.ui.theme.TextMuted
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun HrContactsScreen(
    state: PlacementAppState,
    onBackClick: () -> Unit,
    onTabSelected: (BottomNavTab) -> Unit,
    onAddHrClick: () -> Unit,
    onEditHrClick: (Long) -> Unit,
    onCallHrClick: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredContacts = state.hrContacts.filter {
        it.companyName.contains(searchQuery, ignoreCase = true) ||
            it.hrName.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            PageHeader(
                title = "HR Contacts (${state.hrContacts.size})",
                onBackClick = onBackClick,
                actionLabel = "Add HR",
                onActionClick = onAddHrClick
            )
        },
        bottomBar = {
            PlacementBottomNavFooter(
                selectedTab = BottomNavTab.HR,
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
                placeholder = "Search by company or HR name..."
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (filteredContacts.isEmpty()) {
                EmptyStateCard(
                    title = "No HR contacts yet",
                    subtitle = "Tap + Add HR to share an HR contact with your placement team."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredContacts, key = { it.id }) { contact ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 92.dp)
                                .clickable { onEditHrClick(contact.id) },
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
                                CompanyBadge(companyName = contact.companyName, size = 50.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = contact.companyName,
                                            color = TextPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit HR",
                                            tint = IndigoPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = contact.hrName,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Phone,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = contact.phone,
                                            color = TextPrimary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (contact.email.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Email,
                                                contentDescription = null,
                                                tint = TextSecondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = contact.email,
                                                color = TextSecondary,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Shared by: ${contact.sharedBy} • ${contact.sharedAt}",
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Surface(
                                    onClick = { onCallHrClick("Dial ${contact.hrName}: ${contact.phone}") },
                                    shape = CircleShape,
                                    color = BlueSoft,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Phone,
                                            contentDescription = "Call HR",
                                            tint = BlueAccent,
                                            modifier = Modifier.size(19.dp)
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
fun AddEditHrContactScreen(
    state: PlacementAppState,
    editHrId: Long?,
    onBackClick: () -> Unit,
    onSaved: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val existing = editHrId?.let { id -> state.hrContacts.find { it.id == id } }

    var companyName by remember { mutableStateOf(existing?.companyName ?: "") }
    var hrName by remember { mutableStateOf(existing?.hrName ?: "") }
    var hrPhone by remember { mutableStateOf(existing?.phone ?: "") }
    var hrEmail by remember { mutableStateOf(existing?.email ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            PageHeader(
                title = if (existing == null) "Add HR Contact" else "Edit HR Contact",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            PrimaryActionFooter(
                buttonText = if (saving) "Saving..." else "Save",
                enabled = !saving,
                onClick = {
                    when {
                        companyName.trim().length < 2 -> errorMsg = "Enter a valid company name."
                        hrName.trim().length < 2 -> errorMsg = "Enter HR name."
                        hrPhone.replace(Regex("[\\s\\-()]"), "").length < 10 -> errorMsg = "Enter a valid 10+ digit phone number."
                        else -> {
                            errorMsg = null
                            saving = true
                            scope.launch {
                                runCatching {
                                    state.saveHrContact(
                                        hrId = existing?.id,
                                        companyName = companyName,
                                        hrName = hrName,
                                        phone = hrPhone,
                                        email = hrEmail
                                    )
                                }.onSuccess {
                                    saving = false
                                    onSaved(if (existing == null) "HR contact saved" else "HR contact updated")
                                }.onFailure {
                                    saving = false
                                    errorMsg = it.message ?: "Failed to save HR contact."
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
                        placeholder = "Enter HR full name"
                    )

                    LabeledFormField(
                        label = "HR Phone Number",
                        required = true,
                        value = hrPhone,
                        onValueChange = { hrPhone = it; errorMsg = null },
                        placeholder = "10-digit mobile number",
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
                        shape = RoundedCornerShape(12.dp),
                        color = LavenderInfoBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = IndigoPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Shared By: ${existing?.sharedBy ?: state.currentUser?.name.orEmpty()}",
                                    color = IndigoPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "(authenticated automatically)",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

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
