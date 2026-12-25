package com.srkdevops.placementtracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.PictureAsPdf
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
import com.srkdevops.placementtracker.ui.components.ChatInputFooter
import com.srkdevops.placementtracker.ui.components.ChatPageHeader
import com.srkdevops.placementtracker.ui.components.EmptyStateCard
import com.srkdevops.placementtracker.ui.components.InitialAvatar
import com.srkdevops.placementtracker.ui.model.ChatMessage
import com.srkdevops.placementtracker.ui.model.PlacementAppState
import com.srkdevops.placementtracker.ui.theme.AppBackground
import com.srkdevops.placementtracker.ui.theme.BlueAccent
import com.srkdevops.placementtracker.ui.theme.CardBorder
import com.srkdevops.placementtracker.ui.theme.CardWhite
import com.srkdevops.placementtracker.ui.theme.ChatSentGreen
import com.srkdevops.placementtracker.ui.theme.RedAccent
import com.srkdevops.placementtracker.ui.theme.RedSoft
import com.srkdevops.placementtracker.ui.theme.TextMuted
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun TeamChatScreen(
    state: PlacementAppState,
    onBackClick: () -> Unit,
    onActionFeedback: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var draftMessage by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.chatMessages.size) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
        }
    }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            ChatPageHeader(
                teamTitle = "SRK DevOps Team",
                memberSubtitle = "Team Group Chat (${state.chatMemberCount} Members)",
                onBackClick = onBackClick,
                onMoreClick = {
                    val liveStatus = if (state.isLiveConnected) "Live sync active" else "Reconnecting..."
                    onActionFeedback("${state.chatMemberCount} team members • $liveStatus")
                }
            )
        },
        bottomBar = {
            ChatInputFooter(
                messageText = draftMessage,
                onMessageChange = { draftMessage = it },
                onAttachClick = { onActionFeedback("Real-time text messages enabled") },
                onSendClick = {
                    val text = draftMessage.trim()
                    if (text.isNotBlank()) {
                        draftMessage = ""
                        scope.launch {
                            runCatching { state.sendChatMessage(text) }
                                .onFailure { onActionFeedback(it.message ?: "Failed to send message") }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.chatMessages.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Start your team conversation",
                        subtitle = "Messages sent here sync in real time across your Admin and Coordinator team."
                    )
                }
            } else {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text(
                                text = "Team Channel",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                items(state.chatMessages, key = { it.id }) { msg ->
                    ChatBubbleRow(message = msg)
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleRow(message: ChatMessage) {
    if (message.isMine) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 4.dp
                ),
                color = ChatSentGreen,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.widthIn(max = 270.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                    Text(
                        text = message.text,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = message.time,
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = "Sent",
                            tint = BlueAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            InitialAvatar(
                initials = message.senderInitials,
                bgColor = message.senderBg,
                textColor = message.senderColor,
                size = 34.dp,
                fontSizeSp = 12
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                ),
                color = CardWhite,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.widthIn(max = 265.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                    Text(
                        text = message.senderName,
                        color = message.senderColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (message.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = message.text,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            lineHeight = 19.sp
                        )
                    }
                    if (message.attachment != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AppBackground,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(RedSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = "PDF",
                                        tint = RedAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = message.attachment.fileName,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = message.attachment.fileSize,
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = message.time,
                        color = TextMuted,
                        fontSize = 10.sp,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}
