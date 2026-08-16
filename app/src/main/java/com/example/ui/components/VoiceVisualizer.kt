package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AssistantStatus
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
import kotlin.math.PI
import kotlin.math.sin

enum class VisualizerStyle {
    BARS,
    CONTINUOUS_WAVE,
    DUAL_SINE,
    PULSE_RINGS
}

/**
 * High-fidelity Voice Visualizer supporting dynamic audio wave rendering,
 * responsive RMS amplitudes, and distinct visual modes for Listening vs Speaking phases.
 */
@Composable
fun VoiceVisualizer(
    isListening: Boolean,
    isSpeaking: Boolean,
    audioRmsDb: Float = 0f,
    status: AssistantStatus = AssistantStatus.IDLE,
    style: VisualizerStyle = VisualizerStyle.CONTINUOUS_WAVE,
    modifier: Modifier = Modifier,
    height: Dp = 54.dp,
    primaryColor: Color = NeonCyan,
    secondaryColor: Color = NeonPurple,
    accentColor: Color = CyberMagenta
) {
    val isActive = isListening || isSpeaking || status == AssistantStatus.PROCESSING

    val infiniteTransition = rememberInfiniteTransition(label = "voice_visualizer_anim")

    // Phase wave progression
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isListening -> 1200
                    isSpeaking -> 900
                    status == AssistantStatus.PROCESSING -> 600
                    else -> 4000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    // Breathing pulse for baseline reactivity
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_pulse"
    )

    // Calculate effective amplitude based on RMS decibels + active phase
    val normalizedRms = (audioRmsDb / 10f).coerceIn(0f, 1f)
    val effectiveAmplitude = when {
        isListening -> (0.35f + normalizedRms * 0.65f)
        isSpeaking -> (0.50f + pulse * 0.45f)
        status == AssistantStatus.PROCESSING -> (0.30f + pulse * 0.35f)
        else -> 0.08f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .background(CyberDarkSurface.copy(alpha = 0.6f))
            .border(0.5.dp, CyberDarkCardBorder, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        when (style) {
            VisualizerStyle.CONTINUOUS_WAVE, VisualizerStyle.DUAL_SINE -> {
                ContinuousWaveCanvas(
                    phase = phase,
                    amplitudeFraction = effectiveAmplitude,
                    isListening = isListening,
                    isSpeaking = isSpeaking,
                    isProcessing = status == AssistantStatus.PROCESSING,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    accentColor = accentColor,
                    isDualSine = style == VisualizerStyle.DUAL_SINE
                )
            }
            VisualizerStyle.BARS -> {
                BarsWaveLayout(
                    isActive = isActive,
                    isSpeaking = isSpeaking,
                    amplitudeFraction = effectiveAmplitude,
                    pulse = pulse,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor
                )
            }
            VisualizerStyle.PULSE_RINGS -> {
                PulseRingsCanvas(
                    pulse = pulse,
                    amplitudeFraction = effectiveAmplitude,
                    isListening = isListening,
                    isSpeaking = isSpeaking,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor
                )
            }
        }

        // Status Tag overlay in bottom right
        if (isActive) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            when {
                                isListening -> NeonGreen
                                isSpeaking -> NeonCyan
                                else -> NeonAmber
                            },
                            CircleShape
                        )
                )
                Text(
                    text = when {
                        isListening -> "MIC ACTIVE"
                        isSpeaking -> "SPEAKING"
                        status == AssistantStatus.PROCESSING -> "PROCESSING"
                        else -> "STANDBY"
                    },
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun ContinuousWaveCanvas(
    phase: Float,
    amplitudeFraction: Float,
    isListening: Boolean,
    isSpeaking: Boolean,
    isProcessing: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    isDualSine: Boolean
) {
    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp)) {
        val width = size.width
        val height = size.height
        val centerY = height / 2f
        val maxAmp = (height * 0.42f) * amplitudeFraction

        // Draw Glow Layer / Primary Sine Wave
        val path1 = Path()
        val path2 = Path()
        val path3 = Path()

        val samplePoints = 75
        val dx = width / samplePoints

        for (i in 0..samplePoints) {
            val x = i * dx
            val normX = x / width

            // Envelope to taper ends gently to zero
            val envelope = sin(normX * PI.toFloat())

            // Primary Wave 1
            val y1 = centerY + sin(normX * 3.5f * (2 * PI.toFloat()) + phase) * maxAmp * envelope
            if (i == 0) path1.moveTo(x, y1) else path1.lineTo(x, y1)

            // Secondary Out-of-Phase Wave 2
            val y2 = centerY + sin(normX * 4.2f * (2 * PI.toFloat()) - phase * 1.3f) * (maxAmp * 0.85f) * envelope
            if (i == 0) path2.moveTo(x, y2) else path2.lineTo(x, y2)

            // Tertiary Fast Ripple Wave 3 (when speaking / active)
            if (isDualSine || isSpeaking) {
                val y3 = centerY + sin(normX * 6.0f * (2 * PI.toFloat()) + phase * 1.8f) * (maxAmp * 0.6f) * envelope
                if (i == 0) path3.moveTo(x, y3) else path3.lineTo(x, y3)
            }
        }

        // Draw Secondary / Background harmonic wave
        drawPath(
            path = path2,
            brush = Brush.horizontalGradient(
                listOf(
                    secondaryColor.copy(alpha = 0.5f),
                    accentColor.copy(alpha = 0.7f),
                    primaryColor.copy(alpha = 0.5f)
                )
            ),
            style = Stroke(
                width = if (isSpeaking) 3.5.dp.toPx() else 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // Draw Tertiary Wave if active
        if (isDualSine || isSpeaking) {
            drawPath(
                path = path3,
                brush = Brush.horizontalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.6f),
                        primaryColor.copy(alpha = 0.8f),
                        secondaryColor.copy(alpha = 0.6f)
                    )
                ),
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            )
        }

        // Draw Primary Dominant Wave
        drawPath(
            path = path1,
            brush = Brush.horizontalGradient(
                listOf(
                    primaryColor,
                    NeonCyan,
                    secondaryColor
                )
            ),
            style = Stroke(
                width = if (isListening) 4.dp.toPx() else 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // Center baseline glowing axis for idle/standby feedback
        if (amplitudeFraction < 0.15f) {
            drawLine(
                color = primaryColor.copy(alpha = 0.25f),
                start = Offset(0f, centerY),
                end = Offset(width, centerY),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun BarsWaveLayout(
    isActive: Boolean,
    isSpeaking: Boolean,
    amplitudeFraction: Float,
    pulse: Float,
    primaryColor: Color,
    secondaryColor: Color
) {
    val barCount = 28
    val infiniteTransition = rememberInfiniteTransition(label = "bars_wave")

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        for (i in 0 until barCount) {
            val animOffset by infiniteTransition.animateFloat(
                initialValue = 0.2f,
                targetValue = 0.98f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = (350 + (i * 45) % 400),
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_anim_$i"
            )

            val heightFraction = if (isActive) {
                // Bell curve shape towards center bars
                val centerDist = kotlin.math.abs(i - (barCount / 2f)) / (barCount / 2f)
                val bell = (1f - centerDist * 0.45f).coerceIn(0.2f, 1f)
                (animOffset * amplitudeFraction * bell).coerceIn(0.12f, 1f)
            } else {
                0.10f
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(heightFraction)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(
                                primaryColor,
                                secondaryColor.copy(alpha = 0.85f)
                            )
                        ),
                        shape = RoundedCornerShape(2.dp)
                    )
            )
        }
    }
}

@Composable
private fun PulseRingsCanvas(
    pulse: Float,
    amplitudeFraction: Float,
    isListening: Boolean,
    isSpeaking: Boolean,
    primaryColor: Color,
    secondaryColor: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val baseRadius = (size.height * 0.3f)

        // Wave rings radiating outward
        val ring1Radius = baseRadius + (pulse * 24.dp.toPx() * amplitudeFraction)
        val ring2Radius = baseRadius + ((1f - pulse) * 16.dp.toPx() * amplitudeFraction)

        drawCircle(
            color = primaryColor.copy(alpha = (0.4f * (1f - pulse) * amplitudeFraction).coerceIn(0f, 1f)),
            radius = ring1Radius,
            center = Offset(centerX, centerY)
        )

        drawCircle(
            color = secondaryColor.copy(alpha = (0.35f * pulse * amplitudeFraction).coerceIn(0f, 1f)),
            radius = ring2Radius,
            center = Offset(centerX, centerY)
        )

        // Solid core
        drawCircle(
            brush = Brush.radialGradient(
                listOf(primaryColor, secondaryColor)
            ),
            radius = baseRadius * (0.8f + amplitudeFraction * 0.4f),
            center = Offset(centerX, centerY)
        )
    }
}
