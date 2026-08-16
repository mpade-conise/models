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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AiProviderType
import com.example.engine.permission.PermissionGroup
import com.example.engine.permission.PermissionGroupControlCard
import com.example.engine.permission.PermissionManager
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
import com.example.ui.viewmodel.AssistantViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: AssistantViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val scrollState = rememberScrollState()

    var wakeWordText by remember(settings.wakeWord) { mutableStateOf(settings.wakeWord) }
    var geminiKeyText by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var customKeyText by remember(settings.customApiKey) { mutableStateOf(settings.customApiKey) }
    var customEndpointText by remember(settings.customApiEndpoint) { mutableStateOf(settings.customApiEndpoint) }
    var customModelText by remember(settings.customModelName) { mutableStateOf(settings.customModelName) }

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
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Text("Koni System Settings", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button")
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
            // Section 1: AI Provider Selection (Pluggable AI)
            SettingsSectionHeader("🧠 Pluggable AI Intelligence Layer", NeonCyan)

            Card(
                colors = CardDefaults.cardColors(containerColor = CyberDarkCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberDarkCardBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose active AI brain. Offline device commands always execute locally first without internet.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )

                    ProviderRadioOption(
                        title = "Gemini 3.5 Flash (Recommended)",
                        description = "Fastest, smartest multimodal reasoning via Google Gemini",
                        selected = settings.aiProvider == AiProviderType.GEMINI_FLASH,
                        onSelect = { viewModel.updateSettings(settings.copy(aiProvider = AiProviderType.GEMINI_FLASH)) }
                    )

                    ProviderRadioOption(
                        title = "Offline Local Core",
                        description = "Zero internet required. Local command execution & rule-based engine",
                        selected = settings.aiProvider == AiProviderType.OFFLINE_RULE_BASED,
                        onSelect = { viewModel.updateSettings(settings.copy(aiProvider = AiProviderType.OFFLINE_RULE_BASED)) }
                    )

                    ProviderRadioOption(
                        title = "Gemini 3.1 Pro Preview",
                        description = "Deep reasoning and STEM problem solver",
                        selected = settings.aiProvider == AiProviderType.GEMINI_PRO,
                        onSelect = { viewModel.updateSettings(settings.copy(aiProvider = AiProviderType.GEMINI_PRO)) }
                    )

                    ProviderRadioOption(
                        title = "OpenAI Compatible / Custom Endpoint",
                        description = "Use custom endpoint, GPT-4o, Grok, or local Ollama/LM Studio",
                        selected = settings.aiProvider == AiProviderType.OPENAI_COMPATIBLE || settings.aiProvider == AiProviderType.LOCAL_MODEL,
                        onSelect = { viewModel.updateSettings(settings.copy(aiProvider = AiProviderType.OPENAI_COMPATIBLE)) }
                    )

                    // Gemini Custom API Key Override Field
                    if (settings.aiProvider == AiProviderType.GEMINI_FLASH || settings.aiProvider == AiProviderType.GEMINI_PRO) {
                        OutlinedTextField(
                            value = geminiKeyText,
                            onValueChange = {
                                geminiKeyText = it
                                viewModel.updateSettings(settings.copy(geminiApiKey = it))
                            },
                            label = { Text("Gemini API Key (Optional override)") },
                            placeholder = { Text("Leaves empty to use injected BuildConfig key") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = CyberDarkCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Custom OpenAI / Local endpoint fields
                    if (settings.aiProvider == AiProviderType.OPENAI_COMPATIBLE || settings.aiProvider == AiProviderType.LOCAL_MODEL) {
                        OutlinedTextField(
                            value = customEndpointText,
                            onValueChange = {
                                customEndpointText = it
                                viewModel.updateSettings(settings.copy(customApiEndpoint = it))
                            },
                            label = { Text("Base URL Endpoint") },
                            placeholder = { Text("https://api.openai.com/v1/ or http://10.0.2.2:11434/v1/") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = CyberDarkCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = customKeyText,
                            onValueChange = {
                                customKeyText = it
                                viewModel.updateSettings(settings.copy(customApiKey = it))
                            },
                            label = { Text("API Key") },
                            placeholder = { Text("sk-...") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = CyberDarkCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = customModelText,
                            onValueChange = {
                                customModelText = it
                                viewModel.updateSettings(settings.copy(customModelName = it))
                            },
                            label = { Text("Model Name") },
                            placeholder = { Text("gpt-4o-mini, grok-beta, llama3.2") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = CyberDarkCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Section 2: Voice & Wake Word
            SettingsSectionHeader("🎙️ Voice & Audio Synthesis", NeonPurple)

            Card(
                colors = CardDefaults.cardColors(containerColor = CyberDarkCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberDarkCardBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Wake Word Field
                    OutlinedTextField(
                        value = wakeWordText,
                        onValueChange = {
                            wakeWordText = it
                            viewModel.updateSettings(settings.copy(wakeWord = it))
                        },
                        label = { Text("Custom Wake Word") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Filled.Hearing, contentDescription = null, tint = NeonCyan)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberDarkCardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Always-On Voice Activation Service Toggle ("Hey Con")
                    val isServiceRunning by viewModel.isBackgroundServiceRunning.collectAsState()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Always-On Voice Activation", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                if (isServiceRunning) {
                                    Box(
                                        modifier = Modifier
                                            .background(NeonGreen.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                            .border(1.dp, NeonGreen, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("ACTIVE", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(
                                "Listen for \"Hey con\" continuously in background without opening app",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("Hey con", "Hey conn", "Hey koni").forEach { variant ->
                                    Box(
                                        modifier = Modifier
                                            .background(CyberDarkSurfaceVariant, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(variant, color = NeonCyan, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                        Switch(
                            checked = settings.isBackgroundVoiceServiceEnabled,
                            onCheckedChange = { viewModel.toggleBackgroundService(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NeonGreen
                            ),
                            modifier = Modifier.testTag("always_on_voice_switch")
                        )
                    }

                    // Auto-Speak Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Auto-Speak Responses", color = TextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text("Read assistant answers out loud with TTS", color = TextSecondary, fontSize = 12.sp)
                        }
                        Switch(
                            checked = settings.isAutoSpeakEnabled,
                            onCheckedChange = { viewModel.updateSettings(settings.copy(isAutoSpeakEnabled = it)) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NeonCyan
                            )
                        )
                    }

                    // Force Offline Mode Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Force Offline Mode", color = TextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text("Disable all internet calls and run local only", color = TextSecondary, fontSize = 12.sp)
                        }
                        Switch(
                            checked = settings.isOfflineOnlyMode,
                            onCheckedChange = { viewModel.updateSettings(settings.copy(isOfflineOnlyMode = it)) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ElectricBlue
                            )
                        )
                    }

                    // Speech Rate Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Speech Speed Rate", color = TextPrimary, fontSize = 13.sp)
                            Text("${String.format("%.1f", settings.speechRate)}x", color = NeonCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = settings.speechRate,
                            onValueChange = { viewModel.updateSettings(settings.copy(speechRate = it)) },
                            valueRange = 0.5f..2.0f,
                            steps = 15,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonCyan,
                                activeTrackColor = NeonCyan
                            )
                        )
                    }

                    // Speech Pitch Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Voice Pitch", color = TextPrimary, fontSize = 13.sp)
                            Text("${String.format("%.1f", settings.speechPitch)}x", color = NeonPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = settings.speechPitch,
                            onValueChange = { viewModel.updateSettings(settings.copy(speechPitch = it)) },
                            valueRange = 0.5f..2.0f,
                            steps = 15,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonPurple,
                                activeTrackColor = NeonPurple
                            )
                        )
                    }
                }
            }

            // Section 3: Full Device Control & Permissions
            SettingsSectionHeader("🛡️ System Permissions & Device Control", ElectricBlue)

            val context = androidx.compose.ui.platform.LocalContext.current
            Text(
                "Orchestrate Android system permissions required by Koni to handle voice, phone calls, contact lookup, SMS, calendar scheduling, navigation, and hardware features.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PermissionGroup.values().forEach { group ->
                    PermissionGroupControlCard(group = group)
                }
            }

            Button(
                onClick = { PermissionManager.openAppSettings(context) },
                colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurfaceVariant, contentColor = NeonCyan),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_system_settings_button")
            ) {
                Text("Manage App Permissions in Android Settings", fontSize = 12.sp)
            }

            // Section 4: Data & Maintenance
            SettingsSectionHeader("🧹 Data & Maintenance", NeonRed)

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { viewModel.clearChatHistory() },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberDarkCard, contentColor = NeonRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, NeonRed.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .testTag("clear_history_button")
                ) {
                    Icon(imageVector = Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Chat", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String, accent: Color) {
    Text(
        text = title,
        color = accent,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp
    )
}

@Composable
fun ProviderRadioOption(
    title: String,
    description: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .padding(vertical = 4.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(
                selectedColor = NeonCyan,
                unselectedColor = TextMuted
            )
        )
        Column(modifier = Modifier.padding(start = 4.dp)) {
            Text(text = title, color = if (selected) NeonCyan else TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(text = description, color = TextSecondary, fontSize = 11.sp)
        }
    }
}
