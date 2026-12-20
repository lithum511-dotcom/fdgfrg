package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SupportMessage
import com.example.data.UiState
import com.example.ui.components.AppStrings
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SoftDivider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSupportSheet(
    strings: AppStrings,
    messagesState: UiState<List<SupportMessage>>,
    streamingText: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onSendMessage: (String) -> Unit,
    onCreateTicket: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var input by remember { mutableStateOf("") }
    var showTicketDialog by remember { mutableStateOf(false) }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText) {
        val total = messages.size + (if (streamingText != null) 1 else 0)
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepNavy,
        contentColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = PureWhite, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(strings.aiAssistantTitle, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text("Sinhala • English • Powered by Gemini", style = MaterialTheme.typography.bodySmall, color = NeonBlue)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showTicketDialog = true }) {
                        Icon(Icons.Filled.SupportAgent, null, tint = NeonBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ticket", color = NeonBlue)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, "Close AI chat", tint = SecondaryGray)
                    }
                }
            }

            // Quick Bilingual Suggestion Chips
            val suggestions = listOf(
                "මගේ membership එක තියෙනවද?",
                "මම රු.50 ගෙව්වා",
                "How to upload receipt?",
                "Stream troubleshooting"
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 10.dp)
            ) {
                items(suggestions) { chip ->
                    Surface(
                        color = ElevatedNavy,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, SoftDivider),
                        modifier = Modifier.clickable { onSendMessage(chip) }
                    ) {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Message Thread
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                if (messages.isEmpty() && streamingText == null) {
                    item {
                        ChatBubble(
                            isAi = true,
                            text = if (strings.langCode == "si") {
                                "ආයුබෝවන්! මම BLUE PAY AI සහායක. ඔබේ දින 30ක VIP සාමාජිකත්වය, රු. 50 ගෙවීම්, රිසිට්පත් හෝ සජීවී විකාශන ගැන ඕනෑම දෙයක් සිංහලෙන් හෝ ඉංග්‍රීසියෙන් අසන්න."
                            } else {
                                "Welcome! I'm BLUE PAY AI. Ask me in Sinhala or English about your 30-day VIP membership, LKR 50 payments, receipt verification, or streaming help."
                            }
                        )
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(isAi = msg.sender == "AI", text = msg.text)
                }
                if (streamingText != null) {
                    item {
                        ChatBubble(
                            isAi = true,
                            text = streamingText.ifBlank { "Checking your BLUE PAY account..." }
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = ErrorRose.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Text(errorMessage, color = PureWhite, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }

            // Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(strings.aiPlaceholder, color = SecondaryGray) },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                Surface(
                    color = if (input.isNotBlank() && !isLoading) ElectricBlue else SoftDivider,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = input.isNotBlank() && !isLoading) {
                            val text = input
                            input = ""
                            onSendMessage(text)
                        }
                        .testTag("ai_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = PureWhite, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showTicketDialog) {
        var subject by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTicketDialog = false },
            containerColor = ElevatedNavy,
            titleContentColor = PureWhite,
            textContentColor = SecondaryGray,
            title = { Text("Create Support Ticket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Describe your issue") },
                        minLines = 3,
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (subject.trim().length >= 2 && body.trim().length >= 4) {
                            onCreateTicket(subject.trim(), body.trim())
                            showTicketDialog = false
                        }
                    }
                ) { Text("Submit Ticket", color = NeonBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showTicketDialog = false }) {
                    Text("Cancel", color = SecondaryGray)
                }
            }
        )
    }
}

@Composable
private fun ChatBubble(isAi: Boolean, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isAi) Arrangement.Start else Arrangement.End
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isAi) 4.dp else 16.dp,
                        bottomEnd = if (isAi) 16.dp else 4.dp
                    )
                )
                .background(if (isAi) MidnightNavy else RoyalBlue)
                .border(
                    1.dp,
                    if (isAi) SoftDivider else NeonBlue.copy(alpha = 0.45f),
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isAi) 4.dp else 16.dp,
                        bottomEnd = if (isAi) 16.dp else 4.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite
            )
        }
    }
}
