package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AiProviderType
import com.example.data.model.MemoryEntity
import com.example.ui.screens.LabCard
import com.example.ui.screens.MemoryItemCard
import com.example.ui.screens.ProviderRadioOption
import com.example.ui.screens.SettingsSectionHeader
import com.example.ui.screens.SmartHomeDeviceRow
import com.example.ui.theme.CyberDarkBackground
import com.example.ui.theme.CyberDarkCard
import com.example.ui.theme.CyberDarkCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberDarkSurfaceVariant
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AssistantStatus
import com.example.ui.viewmodel.AssistantUiState
import com.example.ui.viewmodel.AssistantViewModel

enum class DesktopNavTab(val label: String, val icon: ImageVector) {
    WORKSPACE("Workspace", Icons.Filled.Chat),
    MEMORY("Memory Bank", Icons.Filled.Psychology),
    LABS("Experimental Labs", Icons.Filled.Science),
    SETTINGS("System Settings", Icons.Filled.Settings)
}

/**
 * Desktop-First Master-Detail Workspace Layout for desktop displays, wide tablets, and large screens.
 */
@Composable
fun DesktopWorkspaceLayout(
    viewModel: AssistantViewModel,
    uiState: AssistantUiState,
    selectedTab: DesktopNavTab,
    onTabSelected: (DesktopNavTab) -> Unit,
    onOpenVoiceOverlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(CyberDarkBackground)
    ) {
        // 1. Sleek Desktop Navigation Rail (Leftmost)
        DesktopNavigationRail(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            status = uiState.status,
            onMicClick = onOpenVoiceOverlay
        )

        // Vertical Separator
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(CyberDarkCardBorder)
        )

        // 2. Multi-Pane Content Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            when (selectedTab) {
                DesktopNavTab.WORKSPACE -> {
                    // Two-Pane Desktop Workstation: Chat + Telemetry/Quick Action Inspector
                    DesktopDualPaneWorkspace(
                        viewModel = viewModel,
                        uiState = uiState,
                        onOpenVoiceOverlay = onOpenVoiceOverlay
                    )
                }
                DesktopNavTab.MEMORY -> {
                    DesktopMemoryPane(viewModel = viewModel)
                }
                DesktopNavTab.LABS -> {
                    DesktopLabsPane(viewModel = viewModel, uiState = uiState)
                }
                DesktopNavTab.SETTINGS -> {
                    DesktopSettingsPane(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun DesktopNavigationRail(
    selectedTab: DesktopNavTab,
    onTabSelected: (DesktopNavTab) -> Unit,
    status: AssistantStatus,
    onMicClick: () -> Unit
) {
    NavigationRail(
        containerColor = CyberDarkSurface,
        contentColor = TextPrimary,
        modifier = Modifier
            .width(88.dp)
            .fillMaxHeight(),
        header = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
            ) {
                // Desktop Brand Logo
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            brush = Brush.radialGradient(listOf(NeonCyan, ElectricBlue)),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SmartToy,
                        contentDescription = "Koni Desktop",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "KONI",
                    color = NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "DESKTOP",
                    color = TextMuted,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                DesktopNavTab.values().forEach { tab ->
                    val isSelected = selectedTab == tab
                    NavigationRailItem(
                        selected = isSelected,
                        onClick = { onTabSelected(tab) },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = tab.label.split(" ").first(),
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = NeonCyan,
                            selectedTextColor = NeonCyan,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted,
                            indicatorColor = CyberDarkSurfaceVariant
                        ),
                        modifier = Modifier.testTag("desktop_nav_${tab.name.lowercase()}")
                    )
                }
            }

            // Bottom Voice Trigger Orb Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                IconButton(
                    onClick = onMicClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.radialGradient(listOf(NeonPurple, CyberMagenta))
                        )
                        .border(1.5.dp, NeonCyan, CircleShape)
                        .testTag("desktop_mic_orb_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Activate Voice",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "VOICE",
                    color = NeonPurple,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Desktop Dual Pane Workspace: Center Interactive Voice & Conversation Pane + Right Telemetry Side Panel.
 */
@Composable
fun DesktopDualPaneWorkspace(
    viewModel: AssistantViewModel,
    uiState: AssistantUiState,
    onOpenVoiceOverlay: () -> Unit
) {
    val history by viewModel.conversationHistory.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(history.size) {
        if (history.isNotEmpty()) {
            listState.animateScrollToItem(history.size - 1)
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Left Center: Primary Voice Orb, Waveform & Interactive Chat Panel (Flex 60-65%)
        Column(
            modifier = Modifier
                .weight(1.3f)
                .fillMaxHeight()
                .background(CyberDarkBackground)
                .padding(16.dp)
        ) {
            // Desktop Top Header
            DesktopWorkspaceHeader(uiState = uiState, wakeWord = settings.wakeWord)

            Spacer(modifier = Modifier.height(12.dp))

            // Desktop Hero Visualizer & Voice Orb Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberDarkSurface, RoundedCornerShape(16.dp))
                    .border(1.dp, CyberDarkCardBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Interactive Orb
                NeonGlowingOrb(
                    status = uiState.status,
                    audioRmsDb = uiState.audioRmsDb,
                    isListening = uiState.isListening,
                    isSpeaking = uiState.isSpeaking,
                    size = 90.dp,
                    onClick = onOpenVoiceOverlay
                )

                // Wide Dynamic Wave Visualizer & Status Info
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        if (uiState.isListening) NeonGreen else if (uiState.isSpeaking) NeonCyan else NeonPurple,
                                        CircleShape
                                    )
                            )
                            Text(
                                text = "KONI NEURAL ENGINE",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        Text(
                            text = "Model: ${uiState.activeProviderName}",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Desktop Dynamic Waveform
                    VoiceVisualizer(
                        isListening = uiState.isListening,
                        isSpeaking = uiState.isSpeaking,
                        audioRmsDb = uiState.audioRmsDb,
                        status = uiState.status,
                        style = VisualizerStyle.CONTINUOUS_WAVE,
                        height = 42.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Conversation Stream in Center Panel
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(CyberDarkCard.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .border(1.dp, CyberDarkCardBorder, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(history, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onSpeakClick = { text -> viewModel.replaySpeech(text) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Desktop Command Input Bar
            DesktopCommandInputBar(
                inputText = uiState.inputText,
                onInputChanged = { viewModel.onInputTextChanged(it) },
                onSend = {
                    if (uiState.inputText.isNotBlank()) {
                        viewModel.processUserPrompt(uiState.inputText)
                    }
                },
                isListening = uiState.isListening,
                onMicToggle = onOpenVoiceOverlay
            )
        }

        // Vertical Separator
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(CyberDarkCardBorder)
        )

        // Right Supporting Pane: Live Quick Actions, Telemetry & IoT Controls (Flex 35-40%)
        Column(
            modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight()
                .background(CyberDarkSurface)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Right Pane Title
            Text(
                text = "⚡ Real-Time Control Deck",
                color = NeonCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 0.5.sp
            )

            // Desktop Command Shortcuts Grid
            DesktopQuickShortcutsDeck(
                onExecute = { cmd -> viewModel.processUserPrompt(cmd) }
            )

            // Live Performance & Telemetry Widget
            DesktopLiveTelemetryCard(viewModel = viewModel, uiState = uiState)

            // Embedded IoT Smart Peripherals Deck
            DesktopSmartHomeMatrixCard(viewModel = viewModel)
        }
    }
}

@Composable
fun DesktopWorkspaceHeader(uiState: AssistantUiState, wakeWord: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Koni AI Desktop Workstation",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Wake trigger: \"$wakeWord\" • Status: ${uiState.status.label}",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        // Live System Health Badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .background(CyberDarkSurfaceVariant, RoundedCornerShape(12.dp))
                .border(1.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.DesktopWindows,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "DESKTOP MODE",
                color = NeonCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DesktopCommandInputBar(
    inputText: String,
    onInputChanged: (String) -> Unit,
    onSend: () -> Unit,
    isListening: Boolean,
    onMicToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CyberDarkSurface, RoundedCornerShape(16.dp))
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.5f), NeonPurple.copy(alpha = 0.5f))),
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onMicToggle,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isListening) CyberMagenta else NeonCyan)
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = "Voice Input",
                    tint = CyberDarkBackground,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            TextField(
                value = inputText,
                onValueChange = onInputChanged,
                placeholder = {
                    Text(
                        text = "Type any command, calculation, or question (e.g. \"15% of 85\", \"Set timer 5m\", \"Turn on lights\")...",
                        color = TextMuted,
                        fontSize = 13.sp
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
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = onSend,
                enabled = inputText.isNotBlank(),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Send,
                    contentDescription = "Execute Command",
                    tint = if (inputText.isNotBlank()) NeonCyan else TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun DesktopQuickShortcutsDeck(onExecute: (String) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CyberDarkCard),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CyberDarkCardBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("⚡ Desktop Command Deck", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)

            val shortcuts = listOf(
                Pair("💡 Toggle Flashlight", "Toggle flashlight"),
                Pair("⏱️ 5m Timer", "Set timer for 5 minutes"),
                Pair("🧮 15% of 85", "What is 15% of 85?"),
                Pair("🎵 Play Music", "Play music"),
                Pair("🔋 Battery Check", "What is my battery level?"),
                Pair("🌐 Tech News", "What are the latest tech news headlines today?")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                shortcuts.chunked(2).forEach { rowPair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowPair.forEach { (label, cmd) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(CyberDarkSurface, RoundedCornerShape(8.dp))
                                    .border(0.5.dp, CyberDarkCardBorder, RoundedCornerShape(8.dp))
                                    .clickable { onExecute(cmd) }
                                    .padding(vertical = 8.dp, horizontal = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesktopLiveTelemetryCard(viewModel: AssistantViewModel, uiState: AssistantUiState) {
    val totalLogs by viewModel.totalLogsCount.collectAsState()
    val successfulLogs by viewModel.successfulLogsCount.collectAsState()
    val avgLatency by viewModel.averageLatencyMs.collectAsState()

    Card(
        colors = CardDefaults.cardColors(containerColor = CyberDarkCard),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CyberDarkCardBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("📊 Live Telemetry & TTS Queue", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Room DB", color = TextMuted, fontSize = 10.sp)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(CyberDarkSurface, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Column {
                        Text("Total Queries", color = TextMuted, fontSize = 9.sp)
                        Text("$totalLogs", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(CyberDarkSurface, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Column {
                        Text("TTS Engine", color = TextMuted, fontSize = 9.sp)
                        Text(if (uiState.ttsEngineReady) "Ready" else "Booting", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(CyberDarkSurface, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Column {
                        Text("Avg Latency", color = TextMuted, fontSize = 9.sp)
                        Text("${avgLatency?.toInt() ?: 0}ms", color = NeonAmber, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun DesktopSmartHomeMatrixCard(viewModel: AssistantViewModel) {
    var livingRoomLight by remember { mutableStateOf(true) }
    var doorLock by remember { mutableStateOf(true) }

    Card(
        colors = CardDefaults.cardColors(containerColor = CyberDarkCard),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CyberDarkCardBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🏠 Smart Home Peripherals Deck", color = NeonPurple, fontWeight = FontWeight.Bold, fontSize = 13.sp)

            SmartHomeDeviceRow(
                title = "Living Room Cyan Glow",
                subtitle = if (livingRoomLight) "Active 80%" else "Off",
                icon = Icons.Filled.Lightbulb,
                iconTint = if (livingRoomLight) NeonCyan else TextMuted,
                isChecked = livingRoomLight,
                onToggle = {
                    livingRoomLight = it
                    viewModel.processUserPrompt(if (it) "Turned on lights" else "Turned off lights")
                }
            )

            SmartHomeDeviceRow(
                title = "Entrance CyberLock",
                subtitle = if (doorLock) "Securely Locked" else "Unlocked",
                icon = if (doorLock) Icons.Filled.Lock else Icons.Filled.LockOpen,
                iconTint = if (doorLock) NeonGreen else NeonAmber,
                isChecked = doorLock,
                onToggle = { doorLock = it }
            )
        }
    }
}

/**
 * Desktop Memory Pane embedded seamlessly into Master-Detail Layout.
 */
@Composable
fun DesktopMemoryPane(viewModel: AssistantViewModel) {
    val memories by viewModel.memories.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var newKey by remember { mutableStateOf("") }
    var newValue by remember { mutableStateOf("") }

    val filtered = memories.filter {
        it.key.contains(searchQuery, ignoreCase = true) || it.value.contains(searchQuery, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("🧠 Persistent Memory Bank", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Stored facts, offline recall keys, and personal assistant knowledge", color = TextSecondary, fontSize = 13.sp)
            }

            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberDarkBackground),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Filled.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Memory Fact", fontWeight = FontWeight.Bold)
            }
        }

        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search stored facts...", color = TextMuted) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = CyberDarkCardBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // Memory Grid/List
        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No memories found. Tell Koni \"Remember that...\" or click Add Memory Fact.", color = TextMuted)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.id }) { memory ->
                    MemoryItemCard(
                        memory = memory,
                        onDelete = { viewModel.deleteMemory(memory.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Memory Fact", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newKey,
                        onValueChange = { newKey = it },
                        label = { Text("Fact Key (e.g. Favorite Editor)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newValue,
                        onValueChange = { newValue = it },
                        label = { Text("Details (e.g. Android Studio)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newKey.isNotBlank() && newValue.isNotBlank()) {
                            viewModel.addManualMemory(newKey.trim(), newValue.trim(), "general")
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberDarkBackground)
                ) {
                    Text("Save Fact")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = CyberDarkSurface
        )
    }
}

/**
 * Desktop Labs Pane embedded seamlessly into Master-Detail Layout.
 */
@Composable
fun DesktopLabsPane(viewModel: AssistantViewModel, uiState: AssistantUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("🔬 Experimental Feature Labs", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Hardware simulations, multimodal neural testing, and room database analytics", color = TextSecondary, fontSize = 13.sp)

        // Waveform preview card
        LabCard(
            title = "🌊 VoiceVisualizer Continuous Wave Testing",
            subtitle = "Active real-time audio wave rendering during listening and speaking phases",
            accentColor = NeonCyan
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VoiceVisualizer(
                    isListening = uiState.isListening,
                    isSpeaking = uiState.isSpeaking,
                    audioRmsDb = uiState.audioRmsDb,
                    status = uiState.status,
                    style = VisualizerStyle.CONTINUOUS_WAVE,
                    height = 60.dp
                )

                VoiceVisualizer(
                    isListening = uiState.isListening,
                    isSpeaking = uiState.isSpeaking,
                    audioRmsDb = uiState.audioRmsDb,
                    status = uiState.status,
                    style = VisualizerStyle.BARS,
                    height = 48.dp
                )
            }
        }

        // Standalone TTS Queue Tester
        LabCard(
            title = "🔊 Standalone TTS Service Queue",
            subtitle = "Sequential utterance dispatch with zero audio collisions",
            accentColor = NeonPurple
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.testTtsConversationQueue() },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface, contentColor = NeonCyan),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Test Queue Chain")
                }

                if (uiState.isSpeaking || uiState.ttsQueueSize > 0) {
                    Button(
                        onClick = { viewModel.stopTtsPlayback() },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface, contentColor = CyberMagenta),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Stop / Flush")
                    }
                }
            }
        }
    }
}

/**
 * Desktop Settings Pane embedded seamlessly into Master-Detail Layout.
 */
@Composable
fun DesktopSettingsPane(viewModel: AssistantViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("⚙️ Desktop System Configuration", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("AI model selection, voice activation thresholds, and system preferences", color = TextSecondary, fontSize = 13.sp)

        val settings by viewModel.settings.collectAsState()

        SettingsSectionHeader("🧠 Active AI Model Architecture", NeonCyan)

        Card(
            colors = CardDefaults.cardColors(containerColor = CyberDarkCard),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CyberDarkCardBorder, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProviderRadioOption(
                    title = "Gemini 3.5 Flash (Recommended)",
                    description = "Fastest, smartest multimodal reasoning via Google Gemini",
                    selected = settings.aiProvider == AiProviderType.GEMINI_FLASH,
                    onSelect = { viewModel.updateSettings(settings.copy(aiProvider = AiProviderType.GEMINI_FLASH)) }
                )

                ProviderRadioOption(
                    title = "Offline Local Core",
                    description = "Zero internet required. Rule-based offline device actions and calculations",
                    selected = settings.aiProvider == AiProviderType.OFFLINE_RULE_BASED,
                    onSelect = { viewModel.updateSettings(settings.copy(aiProvider = AiProviderType.OFFLINE_RULE_BASED)) }
                )
            }
        }

        SettingsSectionHeader("🧹 Workspace Maintenance", NeonRed)
        Button(
            onClick = { viewModel.clearChatHistory() },
            colors = ButtonDefaults.buttonColors(containerColor = CyberDarkCard, contentColor = NeonRed),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Clear Conversation History")
        }
    }
}
