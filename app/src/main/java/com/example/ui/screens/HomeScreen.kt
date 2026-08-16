package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AssistantStatusBar
import com.example.ui.components.ChatBubble
import com.example.ui.components.DesktopNavTab
import com.example.ui.components.DesktopWorkspaceLayout
import com.example.ui.components.NeonGlowingOrb
import com.example.ui.components.QuickActionChips
import com.example.ui.components.SiriVoiceActivationOverlay
import com.example.ui.components.VoiceVisualizer
import com.example.ui.components.VisualizerStyle
import com.example.ui.theme.CyberDarkBackground
import com.example.ui.theme.CyberDarkCard
import com.example.ui.theme.CyberDarkCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberDarkSurfaceVariant
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AssistantStatus
import com.example.ui.viewmodel.AssistantViewModel

@Composable
fun HomeScreen(
    viewModel: AssistantViewModel,
    onNavigateMemory: () -> Unit,
    onNavigateLabs: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val history by viewModel.conversationHistory.collectAsState()
    val memories by viewModel.memories.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val listState = rememberLazyListState()

    var desktopSelectedTab by remember { mutableStateOf(DesktopNavTab.WORKSPACE) }

    // Auto-scroll to bottom on new messages
    LaunchedEffect(history.size) {
        if (history.isNotEmpty()) {
            listState.animateScrollToItem(history.size - 1)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // Desktop-first architecture threshold (Desktop / Tablet / Wide Screen >= 600.dp)
        val isDesktopLayout = maxWidth >= 600.dp

        if (isDesktopLayout) {
            // Desktop-First Multi-Pane High-Productivity Layout
            DesktopWorkspaceLayout(
                viewModel = viewModel,
                uiState = uiState,
                selectedTab = desktopSelectedTab,
                onTabSelected = { desktopSelectedTab = it },
                onOpenVoiceOverlay = { viewModel.openVoiceActivation() },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Smartphone Responsive Adaptive Fallback
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CyberDarkBackground)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top Status Bar
                AssistantStatusBar(
                    status = uiState.status,
                    providerName = uiState.activeProviderName,
                    wakeWord = settings.wakeWord,
                    memoriesCount = memories.size,
                    onNavigateMemory = onNavigateMemory,
                    onNavigateLabs = onNavigateLabs,
                    onNavigateSettings = onNavigateSettings
                )

                // Center Hero Orb & Waveform Section
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Interactive Glowing Orb
                        NeonGlowingOrb(
                            status = uiState.status,
                            audioRmsDb = uiState.audioRmsDb,
                            isListening = uiState.isListening,
                            isSpeaking = uiState.isSpeaking,
                            size = 130.dp,
                            onClick = { viewModel.openVoiceActivation() }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // High-Fidelity Voice Visualizer with dynamic wave animation
                        VoiceVisualizer(
                            isListening = uiState.isListening,
                            isSpeaking = uiState.isSpeaking,
                            audioRmsDb = uiState.audioRmsDb,
                            status = uiState.status,
                            style = VisualizerStyle.CONTINUOUS_WAVE,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            height = 46.dp
                        )

                        // Transcription or Subtitle Banner
                        AnimatedVisibility(
                            visible = uiState.partialTranscript.isNotBlank() || uiState.isListening,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Text(
                                text = if (uiState.partialTranscript.isNotBlank()) "\"${uiState.partialTranscript}\""
                                else "Listening for command...",
                                color = NeonCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(top = 4.dp, start = 16.dp, end = 16.dp)
                            )
                        }
                    }
                }

                // Quick Action Carousel
                QuickActionChips(
                    onActionClick = { cmd -> viewModel.processUserPrompt(cmd) }
                )

                // Conversation Stream
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    items(history, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            onSpeakClick = { text -> viewModel.replaySpeech(text) }
                        )
                    }
                }

                // Bottom Input Row with Glassmorphism
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .background(
                            color = CyberDarkSurface.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(NeonCyan.copy(alpha = 0.4f), NeonPurple.copy(alpha = 0.4f))
                            ),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = { viewModel.openVoiceActivation() },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    brush = if (uiState.isListening) Brush.linearGradient(listOf(CyberMagenta, CyberMagenta))
                                    else Brush.radialGradient(listOf(NeonCyan, ElectricBlue))
                                )
                                .testTag("bottom_mic_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = "Voice Activation",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        TextField(
                            value = uiState.inputText,
                            onValueChange = { viewModel.onInputTextChanged(it) },
                            placeholder = {
                                Text(
                                    text = if (settings.isOfflineOnlyMode) "Enter offline command..." else "Ask Koni or command...",
                                    color = TextMuted,
                                    fontSize = 14.sp
                                )
                            },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                cursorColor = NeonCyan,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (uiState.inputText.isNotBlank()) {
                                        viewModel.processUserPrompt(uiState.inputText)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field")
                        )

                        IconButton(
                            onClick = {
                                if (uiState.inputText.isNotBlank()) {
                                    viewModel.processUserPrompt(uiState.inputText)
                                }
                            },
                            enabled = uiState.inputText.isNotBlank(),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Send,
                                contentDescription = "Send",
                                tint = if (uiState.inputText.isNotBlank()) NeonCyan else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Siri-Style Voice Activation Overlay (Shared between desktop and smartphone)
        SiriVoiceActivationOverlay(
            isVisible = uiState.isSiriOverlayVisible,
            status = uiState.status,
            audioRmsDb = uiState.audioRmsDb,
            isListening = uiState.isListening,
            isSpeaking = uiState.isSpeaking,
            partialTranscript = uiState.partialTranscript,
            latestResponse = uiState.latestVoiceResponse,
            onMicClick = { viewModel.toggleListening() },
            onCloseClick = { viewModel.closeVoiceActivation() },
            onReplaySpeech = { text -> viewModel.replaySpeech(text) },
            onSuggestionClick = { cmd -> viewModel.processUserPrompt(cmd, isFromVoice = true) }
        )
    }
}
