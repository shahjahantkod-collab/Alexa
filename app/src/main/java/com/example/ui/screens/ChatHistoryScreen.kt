package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserPreferences
import com.example.domain.model.AssistantStatus
import com.example.domain.model.ChatMessage
import com.example.domain.model.UiState
import com.example.ui.AlexaViewModel
import com.example.ui.components.HoloGlassCard
import com.example.ui.theme.LocalAlexaHoloColors

@Composable
fun ChatHistoryScreen(
    viewModel: AlexaViewModel,
    prefs: UserPreferences,
    status: AssistantStatus,
    messagesState: UiState<List<ChatMessage>>
) {
    val holo = LocalAlexaHoloColors.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("NEURAL DIALOG", style = MaterialTheme.typography.titleLarge, color = holo.primaryGlow)
                    Text(
                        "${prefs.aiEngineMode.label} • Context-Aware Memory",
                        style = MaterialTheme.typography.labelSmall,
                        color = holo.textMuted
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.clearChatHistory() },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear Chat History",
                            tint = holo.textMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Cognitive Tools (Translate, Summarize, Calculate)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { inputText = "Translate to Bangla and Hindi: " },
                    leadingIcon = { Icon(Icons.Default.Translate, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Translate") }
                )
                AssistChip(
                    onClick = { inputText = "Summarize this clearly: " },
                    leadingIcon = { Icon(Icons.Default.Summarize, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Summarize") }
                )
                AssistChip(
                    onClick = { inputText = "Calculate and explain: " },
                    leadingIcon = { Icon(Icons.Default.Calculate, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Calculate / Learn") }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (messagesState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = holo.primaryGlow
                        )
                    }
                    is UiState.Error -> {
                        HoloGlassCard(modifier = Modifier.align(Alignment.Center)) {
                            Text(
                                text = messagesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (messages.isEmpty()) {
                            HoloGlassCard(modifier = Modifier.align(Alignment.Center)) {
                                Icon(
                                    imageVector = Icons.Default.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = holo.primaryGlow,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Start a conversation with Alexa in Bangla, English, or Hindi. Context is synced securely to your cloud profile.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = holo.textMuted
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(messages, key = { it.id }) { msg ->
                                    val isUser = msg.role == "USER"
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(
                                                topStart = 18.dp,
                                                topEnd = 18.dp,
                                                bottomStart = if (isUser) 18.dp else 4.dp,
                                                bottomEnd = if (isUser) 4.dp else 18.dp
                                            ),
                                            color = if (isUser) holo.secondaryGlow.copy(alpha = 0.24f) else holo.cardGlass,
                                            modifier = Modifier.widthIn(max = 520.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = if (isUser) "YOU" else "ALEXA • ${msg.intentTag}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isUser) holo.secondaryGlow else holo.primaryGlow
                                                    )
                                                    if (!isUser) {
                                                        IconButton(
                                                            onClick = {
                                                                viewModel.speakMessageAloud(msg.text, msg.language)
                                                            },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                                contentDescription = "Speak aloud",
                                                                tint = holo.primaryGlow,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = msg.text,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = holo.textPrimary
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

            if (status == AssistantStatus.THINKING) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Alexa is thinking...",
                    style = MaterialTheme.typography.labelMedium,
                    color = holo.primaryGlow
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = { viewModel.startVoiceInput() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(holo.cardGlass)
                        .testTag("chat_mic_button")
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Voice Input", tint = holo.primaryGlow)
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Message Alexa...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank()) {
                                viewModel.sendCommand(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = holo.primaryGlow,
                        unfocusedBorderColor = holo.borderGlow,
                        focusedContainerColor = holo.cardGlass,
                        unfocusedContainerColor = holo.cardGlass
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_text_input")
                )
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            viewModel.sendCommand(inputText)
                            inputText = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(holo.buttonShape)
                        .background(holo.primaryGlow)
                        .testTag("chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = holo.onAccent)
                }
            }
        }
    }
}
