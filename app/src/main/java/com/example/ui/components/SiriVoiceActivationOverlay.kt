package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberDarkBackground
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AssistantStatus
import kotlin.math.cos
import kotlin.math.sin

/**
 * Siri-style Voice Activation Overlay with animated fluid glowing rings,
 * real-time audio waveform orb, speech recognition transcription,
 * and live conversational response stream.
 */
@Composable
fun SiriVoiceActivationOverlay(
    isVisible: Boolean,
    status: AssistantStatus,
    audioRmsDb: Float,
    isListening: Boolean,
    isSpeaking: Boolean,
    partialTranscript: String,
    latestResponse: String,
    onMicClick: () -> Unit,
    onCloseClick: () -> Unit,
    onReplaySpeech: (String) -> Unit,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(250)) + slideInVertically(tween(300)) { it / 4 },
        exit = fadeOut(tween(200)) + slideOutVertically(tween(250)) { it / 4 }
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(CyberDarkBackground.copy(alpha = 0.88f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* Consume taps */ }
        ) {
            // Ambient Siri-style perimeter screen glow
            SiriPerimeterGlow(
                isListening = isListening,
                isSpeaking = isSpeaking,
                audioRmsDb = audioRmsDb
            )

            // Content Column
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Action Bar with Dismiss & Provider Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(CyberDarkSurface.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .border(1.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Gemini Flash AI Voice",
                            color = NeonCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IconButton(
                        onClick = onCloseClick,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CyberDarkSurface.copy(alpha = 0.6f))
                            .testTag("siri_overlay_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Voice Activation",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Middle Content: Transcription / Assistant Response
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(vertical = 16.dp)
                ) {
                    // Status Badge
                    Text(
                        text = when {
                            isListening -> "Listening to your voice..."
                            status == AssistantStatus.PROCESSING -> "Thinking with Gemini AI..."
                            isSpeaking -> "Koni is responding..."
                            else -> "Tap the orb or speak"
                        },
                        color = when {
                            isListening -> NeonCyan
                            isSpeaking -> CyberMagenta
                            else -> TextMuted
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Real-time spoken transcript or conversational response
                    if (partialTranscript.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CyberDarkSurface.copy(alpha = 0.9f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "\"$partialTranscript\"",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else if (latestResponse.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CyberDarkSurface.copy(alpha = 0.9f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = latestResponse,
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(
                                        onClick = { onReplaySpeech(latestResponse) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VolumeUp,
                                            contentDescription = "Replay Speech",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Quick Suggestions when idle
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "Try saying:",
                                color = TextMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            listOf(
                                "Explain quantum computing simply",
                                "What's the weather like in Tokyo?",
                                "Set a timer for 5 minutes",
                                "Turn on flashlight"
                            ).forEach { suggestion ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CyberDarkSurface.copy(alpha = 0.6f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .padding(vertical = 4.dp)
                                        .clickable { onSuggestionClick(suggestion) }
                                ) {
                                    Text(
                                        text = suggestion,
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Siri Orb, Voice Visualizer Wave & Controls
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Real-time dynamic voice visualizer wave
                    VoiceVisualizer(
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        audioRmsDb = audioRmsDb,
                        status = status,
                        style = VisualizerStyle.DUAL_SINE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        height = 48.dp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    SiriFluidGlowingOrb(
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        audioRmsDb = audioRmsDb,
                        onClick = onMicClick
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (isListening) "Listening... Tap orb to cancel" else if (isSpeaking) "Speaking response..." else "Tap orb or say \"Hey Con\"",
                        color = if (isListening) NeonGreen else if (isSpeaking) NeonCyan else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Animated Siri Liquid Glowing Orb with multiple rotating gradient waveforms.
 */
@Composable
fun SiriFluidGlowingOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    audioRmsDb: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "siri_fluid_orb")

    val rotation1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rot1"
    )

    val rotation2 by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rot2"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val rmsBoost = (audioRmsDb / 10f).coerceIn(0f, 0.4f)
    val totalScale = if (isListening || isSpeaking) (pulseScale + rmsBoost) else 1f

    Box(
        modifier = modifier
            .size(130.dp)
            .clip(CircleShape)
            .clickable { onClick() }
            .testTag("siri_fluid_orb_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val baseRadius = (size.minDimension / 2.2f) * totalScale

            // Outer Glow Layer
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isListening) NeonCyan.copy(alpha = 0.7f) else CyberMagenta.copy(alpha = 0.7f),
                        NeonPurple.copy(alpha = 0.4f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.35f
                ),
                center = center,
                radius = baseRadius * 1.35f
            )

            // Dynamic Siri Swirling Ribbons
            val ribbonCount = 5
            for (i in 0 until ribbonCount) {
                val angleOffset = (i * 360f / ribbonCount) + if (i % 2 == 0) rotation1 else rotation2
                val rad = Math.toRadians(angleOffset.toDouble())
                val offsetX = (cos(rad) * baseRadius * 0.25f).toFloat()
                val offsetY = (sin(rad) * baseRadius * 0.25f).toFloat()

                val ribbonColor = when (i % 4) {
                    0 -> NeonCyan
                    1 -> CyberMagenta
                    2 -> ElectricBlue
                    else -> NeonPurple
                }

                drawCircle(
                    color = ribbonColor.copy(alpha = 0.55f),
                    center = Offset(center.x + offsetX, center.y + offsetY),
                    radius = baseRadius * 0.65f
                )
            }

            // Central Core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f),
                        if (isListening) NeonCyan else CyberMagenta,
                        ElectricBlue.copy(alpha = 0.8f)
                    ),
                    center = center,
                    radius = baseRadius * 0.55f
                ),
                center = center,
                radius = baseRadius * 0.55f
            )

            // Neon Glowing Rim Ring
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        NeonCyan,
                        CyberMagenta,
                        ElectricBlue,
                        NeonPurple,
                        NeonCyan
                    )
                ),
                center = center,
                radius = baseRadius * 0.85f,
                style = Stroke(width = 3.dp.toPx())
            )
        }

        // Center Mic Icon
        Icon(
            imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(32.dp)
        )
    }
}

/**
 * Siri-style fluid perimeter screen glow that pulses with speech audio level.
 */
@Composable
fun SiriPerimeterGlow(
    isListening: Boolean,
    isSpeaking: Boolean,
    audioRmsDb: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "siri_perimeter")
    val glowPhase by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "perimeter_glow"
    )

    val rmsBoost = (audioRmsDb / 10f).coerceIn(0f, 0.4f)
    val alpha = ((glowPhase + rmsBoost) * 0.5f).coerceIn(0.2f, 0.9f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .border(
                width = 3.dp,
                brush = Brush.sweepGradient(
                    listOf(
                        NeonCyan.copy(alpha = alpha),
                        CyberMagenta.copy(alpha = alpha),
                        ElectricBlue.copy(alpha = alpha),
                        NeonPurple.copy(alpha = alpha),
                        NeonCyan.copy(alpha = alpha)
                    )
                ),
                shape = androidx.compose.ui.graphics.RectangleShape
            )
    )
}
