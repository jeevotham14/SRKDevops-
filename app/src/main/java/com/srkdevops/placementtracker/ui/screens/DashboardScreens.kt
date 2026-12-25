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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.srkdevops.placementtracker.ui.components.KpiStatCard
import com.srkdevops.placementtracker.ui.components.PlacementBottomNavFooter
import com.srkdevops.placementtracker.ui.model.BottomNavTab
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
import com.srkdevops.placementtracker.ui.theme.LavenderInfoBg
import com.srkdevops.placementtracker.ui.theme.OnlineDotGreen
import com.srkdevops.placementtracker.ui.theme.OrangeAccent
import com.srkdevops.placementtracker.ui.theme.OrangeSoft
import com.srkdevops.placementtracker.ui.theme.PurpleAccent
import com.srkdevops.placementtracker.ui.theme.PurpleSoft
import com.srkdevops.placementtracker.ui.theme.RedAccent
import com.srkdevops.placementtracker.ui.theme.RedSoft
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary

/**
 * Coordinator Dashboard: accessible by both Coordinator and Admin (Admin can switch between Admin & Coordinator views).
 */
@Composable
fun CoordinatorDashboardScreen(
    state: PlacementAppState,
    onMenuClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onTabSelected: (BottomNavTab) -> Unit,
    onStudentClick: (Long) -> Unit,
    onViewAllStudents: () -> Unit,
    onSwitchToAdminDashboard: (() -> Unit)? = null
) {
    val user = state.currentUser
    val dash = state.coordinatorDashboard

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
                                "Admin (Coordinator View)"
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
                            title = "Company\nCalls",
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
                            title = "Interviews",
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
                        text = "Student Updates",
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
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            dash.updates.forEachIndexed { index, student ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onStudentClick(student.id) }
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(OnlineDotGreen)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = student.name,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.width(96.dp)
                                    )
                                    Text(
                                        text = "${student.callsCount} Calls, ${student.interviewsCount} Interviews",
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (index < dash.updates.lastIndex) {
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
        }
    }
}

/**
 * Admin Dashboard: strictly available to ADMIN accounts only.
 * Displays Admin Invite Code (for Coordinator FK registration), team KPIs, Coordinator Performance table,
 * and a quick switch to Coordinator Dashboard view.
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
                            title = "Coordinators",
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
                            title = "Company\nCalls",
                            value = adminDash.companyCalls.toString(),
                            icon = Icons.Default.Phone,
                            iconBg = GreenSoft,
                            iconTint = GreenAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { onTabSelected(BottomNavTab.CALLS) }
                        )
                        KpiStatCard(
                            title = "Interviews",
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
                            title = "Selected",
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
        }
    }
}
