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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srkdevops.placementtracker.ui.components.EmptyStateCard
import com.srkdevops.placementtracker.ui.components.FeedbackDot
import com.srkdevops.placementtracker.ui.components.PageHeader
import com.srkdevops.placementtracker.ui.model.NotificationItem
import com.srkdevops.placementtracker.ui.model.PlacementAppState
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
import com.srkdevops.placementtracker.ui.theme.TextMuted
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * Dedicated Notifications page showing ONLY unseen/new updates.
 * Once viewed on this visit, seen items are hidden on subsequent visits until new updates arrive.
 */
@Composable
fun NotificationsScreen(
    state: PlacementAppState,
    onBackClick: () -> Unit,
    onOpenStudent: (Long) -> Unit,
    onOpenHr: () -> Unit,
    onOpenChat: () -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val filters = listOf("All", "Today", "Calls & Feedback", "HR & Chat")
    var selectedFilter by remember { mutableStateOf("All") }

    // Capture what was already seen BEFORE this visit so current new notifications remain visible
    // during this visit, while the bell badge clears immediately and won't re-show them next visit.
    val previouslySeenIds = remember { state.seenNotificationIds.toSet() }

    LaunchedEffect(Unit) {
        runCatching { state.fetchNotifications() }
            .onSuccess { state.markNotificationsSeen() }
    }

    val visibleNewNotifications = state.notifications.filter { it.id !in previouslySeenIds }
    val filtered = visibleNewNotifications.filter { item ->
        when (selectedFilter) {
            "Today" -> item.isToday
            "Calls & Feedback" -> item.category == "CALL" || item.category == "FEEDBACK" || item.category == "STUDENT"
            "HR & Chat" -> item.category == "HR" || item.category == "CHAT"
            else -> true
        }
    }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            PageHeader(
                title = "Notifications (${visibleNewNotifications.size})",
                onBackClick = onBackClick,
                actionLabel = "Refresh",
                onActionClick = {
                    scope.launch {
                        runCatching {
                            state.refreshAll()
                            state.markNotificationsSeen()
                        }.onSuccess {
                            onMessage("Checked for new updates")
                        }.onFailure {
                            onMessage(it.message ?: "Failed to refresh")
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
        ) {
            Surface(color = CardWhite) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        filters.forEach { tab ->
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
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.82f)
                                        .height(2.5.dp)
                                        .background(if (isSelected) IndigoPrimary else CardWhite)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = CardBorder)
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "No new notifications",
                        subtitle = "You're all caught up. New updates to students, calls, feedback, HR contacts, or chat will appear here."
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        NotificationCard(
                            item = item,
                            onClick = {
                                when (item.category) {
                                    "CALL", "FEEDBACK", "STUDENT" -> {
                                        if (item.targetId > 0) onOpenStudent(item.targetId)
                                    }
                                    "HR" -> onOpenHr()
                                    "CHAT" -> onOpenChat()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: NotificationItem,
    onClick: () -> Unit
) {
    val (icon, bg, tint) = when (item.category) {
        "FEEDBACK" -> Triple(Icons.Default.Feedback, OrangeSoft, OrangeAccent)
        "CALL" -> Triple(Icons.Default.Phone, GreenSoft, GreenAccent)
        "STUDENT" -> Triple(Icons.Default.Person, BlueSoft, BlueAccent)
        "HR" -> Triple(Icons.Default.Badge, PurpleSoft, PurpleAccent)
        else -> Triple(Icons.Default.ChatBubbleOutline, BlueSoft, BlueAccent)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 86.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.45f)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (item.category == "FEEDBACK" || item.category == "CALL") {
                            FeedbackDot(feedback = item.feedback, size = 8.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = item.title,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = PurpleSoft
                    ) {
                        Text(
                            text = "NEW",
                            color = IndigoPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.subtitle,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = if (item.isToday) "Today • ${item.timeLabel}" else item.timeLabel,
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }
    }
}
