package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.runtime.collectAsState
import com.example.data.model.InteractionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.Composable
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
import com.example.ui.components.VoiceVisualizer
import com.example.ui.components.VisualizerStyle
import com.example.ui.theme.CyberDarkBackground
import com.example.ui.theme.CyberDarkCard
import com.example.ui.theme.CyberDarkCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AssistantViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabsScreen(
    viewModel: AssistantViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val uiState by viewModel.uiState.collectAsState()

    // Smart Home State Mockups
    var livingRoomLight by remember { mutableStateOf(true) }
    var neonAmbianceLight by remember { mutableStateOf(true) }
    var smartPlugState by remember { mutableStateOf(false) }
    var doorLockState by remember { mutableStateOf(true) }
    var thermostatTemp by remember { mutableFloatStateOf(72f) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(CyberDarkBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Science,
                            contentDescription = null,
                            tint = NeonPurple,
                            modifier = Modifier.size(24.dp)
                        )
                        Text("Koni Experimental Labs", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("labs_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CyberDarkBackground
                )
            )
        },
        containerColor = CyberDarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Lab 1: Smart Home IoT Matrix
            LabCard(
                title = "🏠 Smart Home IoT Control Matrix",
                subtitle = "Voice-controllable IoT peripherals with real-time feedback",
                accentColor = NeonCyan
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Living Room Neon Lights
                    SmartHomeDeviceRow(
                        title = "Living Room Cyan Glow",
                        subtitle = if (livingRoomLight) "Active • 80% Brightness" else "Powered Off",
                        icon = Icons.Filled.Lightbulb,
                        iconTint = if (livingRoomLight) NeonCyan else TextMuted,
                        isChecked = livingRoomLight,
                        onToggle = {
                            livingRoomLight = it
                            viewModel.processUserPrompt(if (it) "Turned on living room lights" else "Turned off living room lights")
                        }
                    )

                    // Cyber Ambient Hue
                    SmartHomeDeviceRow(
                        title = "Ambient Purple Backlight",
                        subtitle = if (neonAmbianceLight) "Active • Synthwave Mode" else "Standby",
                        icon = Icons.Filled.Lightbulb,
                        iconTint = if (neonAmbianceLight) NeonPurple else TextMuted,
                        isChecked = neonAmbianceLight,
                        onToggle = { neonAmbianceLight = it }
                    )

                    // Smart Lock
                    SmartHomeDeviceRow(
                        title = "Front Entrance CyberLock",
                        subtitle = if (doorLockState) "Securely Locked" else "Unlocked",
                        icon = if (doorLockState) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        iconTint = if (doorLockState) NeonGreen else NeonAmber,
                        isChecked = doorLockState,
                        onToggle = { doorLockState = it }
                    )

                    // Thermostat Control
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberDarkSurface, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(imageVector = Icons.Filled.Thermostat, contentDescription = null, tint = CyberMagenta)
                            Column {
                                Text("Climate Control", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Eco Cooling Mode", color = TextSecondary, fontSize = 12.sp)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { thermostatTemp -= 1 },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(CyberDarkCard, CircleShape)
                            ) {
                                Text("-", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                            Text("${thermostatTemp.toInt()}°F", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            IconButton(
                                onClick = { thermostatTemp += 1 },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(CyberDarkCard, CircleShape)
                            ) {
                                Text("+", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }

            // Lab 2: Camera Vision Neural Pipeline
            LabCard(
                title = "📷 Multimodal Camera Vision",
                subtitle = "Analyze surroundings, detect objects, and describe scenes using Gemini Vision",
                accentColor = CyberMagenta
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Connects device camera frames directly with Gemini multimodal tokens to answer questions like \"What kind of plant is this?\" or \"Translate this sign\".",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = { viewModel.processUserPrompt("Open camera") },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface, contentColor = CyberMagenta),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CyberMagenta.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    ) {
                        Icon(imageVector = Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Launch Vision Capture")
                    }
                }
            }

            // Lab 3: Document & Text OCR Scanner
            LabCard(
                title = "📄 Text Recognition (OCR) Engine",
                subtitle = "Extract text from receipts, documents, and business cards instantly",
                accentColor = NeonAmber
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Extracts strings from camera streams and immediately copies or runs calculations on extracted numeric figures.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = { viewModel.processUserPrompt("Open camera") },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface, contentColor = NeonAmber),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, NeonAmber.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    ) {
                        Icon(imageVector = Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Scanner")
                    }
                }
            }

            // Lab 4: Live Web Search Grounding
            LabCard(
                title = "🌐 Real-Time Web Search Synthesizer",
                subtitle = "Ground answers with live web queries and citations",
                accentColor = ElectricBlue
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Performs web queries for live sports scores, flight statuses, and breaking world updates.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = { viewModel.processUserPrompt("What are the latest tech news headlines today?") },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface, contentColor = ElectricBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ElectricBlue.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    ) {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Search Tech News")
                    }
                }
            }

            // Lab 5: Local Room Database Interaction & Telemetry Logs
            val interactionLogs by viewModel.interactionLogs.collectAsState()
            val totalLogs by viewModel.totalLogsCount.collectAsState()
            val successfulLogs by viewModel.successfulLogsCount.collectAsState()
            val averageLatency by viewModel.averageLatencyMs.collectAsState()

            LabCard(
                title = "📊 Room Database Interaction Logs",
                subtitle = "On-device SQLite telemetry, latencies & command audits",
                accentColor = NeonGreen
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Metrics Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Metric 1: Total Logs
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(CyberDarkSurface, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("Total Logs", color = TextMuted, fontSize = 10.sp)
                                Text("$totalLogs", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }

                        // Metric 2: Success Rate
                        val successRate = if (totalLogs > 0) ((successfulLogs.toFloat() / totalLogs) * 100).toInt() else 100
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(CyberDarkSurface, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("Success", color = TextMuted, fontSize = 10.sp)
                                Text("$successRate%", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }

                        // Metric 3: Avg Latency
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(CyberDarkSurface, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("Avg Latency", color = TextMuted, fontSize = 10.sp)
                                val latStr = averageLatency?.let { "${it.toInt()}ms" } ?: "0ms"
                                Text(latStr, color = NeonAmber, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                    }

                    // Recent Logs List
                    if (interactionLogs.isEmpty()) {
                        Text(
                            text = "No interaction logs recorded yet. Speak a voice command or send a message to generate logs.",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                    } else {
                        Text(
                            text = "Recent Interactions (${interactionLogs.take(5).size} of $totalLogs)",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        val dateFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

                        interactionLogs.take(5).forEach { log ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CyberDarkSurface.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                    .border(0.5.dp, CyberDarkCardBorder, RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (log.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Error,
                                                contentDescription = null,
                                                tint = if (log.isSuccess) NeonGreen else CyberMagenta,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = log.interactionType.name,
                                                color = if (log.isSuccess) NeonCyan else CyberMagenta,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Text(
                                            text = "${dateFormat.format(Date(log.timestamp))} • ${log.latencyMs}ms",
                                            color = TextMuted,
                                            fontSize = 9.sp
                                        )
                                    }

                                    Text(
                                        text = "Prompt: \"${log.promptText}\"",
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )

                                    if (!log.responseText.isNullOrBlank()) {
                                        Text(
                                            text = "Response: ${log.responseText.take(80)}...",
                                            color = TextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Clear Logs Button
                        Button(
                            onClick = { viewModel.clearInteractionLogs() },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface, contentColor = CyberMagenta),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CyberMagenta.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        ) {
                            Icon(imageVector = Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Room Telemetry Logs")
                        }
                    }
                }
            }

            // Lab 6: Standalone Text-To-Speech Queue Engine
            LabCard(
                title = "🔊 Standalone TTS Queue Engine",
                subtitle = "Thread-safe utterance queue for uninterrupted ongoing conversations",
                accentColor = NeonCyan
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Queue Status & Metric Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Metric 1: Engine Status
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(CyberDarkSurface, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("TTS Engine", color = TextMuted, fontSize = 10.sp)
                                Text(
                                    if (uiState.ttsEngineReady) "Ready" else "Booting...",
                                    color = if (uiState.ttsEngineReady) NeonGreen else NeonAmber,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        // Metric 2: Queue Depth
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(CyberDarkSurface, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("Queue Depth", color = TextMuted, fontSize = 10.sp)
                                Text(
                                    "${uiState.ttsQueueSize} utterances",
                                    color = if (uiState.ttsQueueSize > 0) NeonCyan else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        // Metric 3: Speaking State
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(CyberDarkSurface, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("Playback", color = TextMuted, fontSize = 10.sp)
                                Text(
                                    if (uiState.isSpeaking) "Speaking..." else "Idle",
                                    color = if (uiState.isSpeaking) NeonPurple else TextMuted,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    // Active Spoken Utterance Inspector
                    if (!uiState.currentSpokenText.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NeonCyan.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                .border(1.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(imageVector = Icons.Filled.RecordVoiceOver, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Current: \"${uiState.currentSpokenText}\"",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Text(
                        text = "The standalone KoniTtsService maintains an independent Android lifecycle with a FIFO/Priority queue to buffer streaming AI sentences and sequential dialog without audio cutoffs.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )

                    // Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.testTtsConversationQueue() },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface, contentColor = NeonCyan),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        ) {
                            Icon(imageVector = Icons.Filled.QueueMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Test Queue Chain", fontSize = 12.sp)
                        }

                        if (uiState.isSpeaking || uiState.ttsQueueSize > 0) {
                            Button(
                                onClick = { viewModel.stopTtsPlayback() },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface, contentColor = CyberMagenta),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, CyberMagenta.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            ) {
                                Icon(imageVector = Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Stop / Flush", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Lab 7: Voice Visualizer Wave Modes & Real-Time Amplitude
            LabCard(
                title = "🌊 VoiceVisualizer Dynamic Wave Modes",
                subtitle = "Continuous sine waveforms with live RMS decibel modulation",
                accentColor = NeonPurple
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Interactive Waveform Preview
                    VoiceVisualizer(
                        isListening = uiState.isListening,
                        isSpeaking = uiState.isSpeaking,
                        audioRmsDb = uiState.audioRmsDb,
                        status = uiState.status,
                        style = VisualizerStyle.CONTINUOUS_WAVE,
                        height = 64.dp
                    )

                    // Alternate Bars Waveform Preview
                    VoiceVisualizer(
                        isListening = uiState.isListening,
                        isSpeaking = uiState.isSpeaking,
                        audioRmsDb = uiState.audioRmsDb,
                        status = uiState.status,
                        style = VisualizerStyle.BARS,
                        height = 44.dp
                    )

                    Text(
                        text = "Why mic/speech might not register audio in the browser emulator: Web browsers and cloud streaming containers do not route physical host audio devices to the guest Android SpeechRecognizer unless simulated. Koni includes fallback animated transitions so wave responses operate fluidly regardless of hardware audio availability.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun LabCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CyberDarkCard),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.4f), CyberDarkCardBorder)),
                RoundedCornerShape(16.dp)
            )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text(text = title, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(text = subtitle, color = TextSecondary, fontSize = 12.sp)
            }
            content()
        }
    }
}

@Composable
fun SmartHomeDeviceRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    isChecked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .background(CyberDarkSurface, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Column {
                Text(text = title, color = TextPrimary, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                Text(text = subtitle, color = TextSecondary, fontSize = 11.sp)
            }
        }
        Switch(
            checked = isChecked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = iconTint
            )
        )
    }
}
