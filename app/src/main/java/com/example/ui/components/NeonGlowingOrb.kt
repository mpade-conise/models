package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyberDarkBackground
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.viewmodel.AssistantStatus
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NeonGlowingOrb(
    status: AssistantStatus,
    audioRmsDb: Float,
    isListening: Boolean,
    isSpeaking: Boolean,
    size: Dp = 180.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_pulse")

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    // Dynamic RMS audio amplification
    val dynamicRmsScale = if (isListening) (1f + (audioRmsDb / 12f).coerceIn(0f, 0.45f)) else 1f

    val primaryColor = when (status) {
        AssistantStatus.LISTENING -> NeonCyan
        AssistantStatus.PROCESSING -> NeonPurple
        AssistantStatus.SPEAKING -> CyberMagenta
        AssistantStatus.OFFLINE -> ElectricBlue
        AssistantStatus.ERROR -> Color(0xFFFF5252)
        AssistantStatus.IDLE -> NeonCyan
    }

    val secondaryColor = when (status) {
        AssistantStatus.LISTENING -> ElectricBlue
        AssistantStatus.PROCESSING -> CyberMagenta
        AssistantStatus.SPEAKING -> NeonPurple
        AssistantStatus.OFFLINE -> NeonGreen
        AssistantStatus.ERROR -> NeonPurple
        AssistantStatus.IDLE -> NeonPurple
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .testTag("neon_orb_button")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = size / 2)
            ) { onClick() }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2, this.size.height / 2)
            val baseRadius = (this.size.minDimension / 2) * 0.72f * pulseScale * dynamicRmsScale

            // Outer Aura Glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.35f * glowAlpha),
                        secondaryColor.copy(alpha = 0.15f * glowAlpha),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.55f
                ),
                radius = baseRadius * 1.55f,
                center = center
            )

            // Outer Ring 1 - Rotating dashed orbital arcs
            val ringRadius = baseRadius * 1.15f
            val numDots = 16
            for (i in 0 until numDots) {
                val angle = Math.toRadians((rotationAngle + (i * (360.0 / numDots))).toDouble())
                val dotCenter = Offset(
                    center.x + (ringRadius * cos(angle)).toFloat(),
                    center.y + (ringRadius * sin(angle)).toFloat()
                )
                val dotAlpha = if (i % 2 == 0) 0.8f else 0.4f
                drawCircle(
                    color = primaryColor.copy(alpha = dotAlpha),
                    radius = if (i % 4 == 0) 3.5f else 2f,
                    center = dotCenter
                )
            }

            // Ring 2 - Counter-rotating gradient stroke
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        primaryColor,
                        secondaryColor,
                        primaryColor.copy(alpha = 0.2f),
                        primaryColor
                    ),
                    center = center
                ),
                radius = ringRadius * 0.95f,
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Inner Core Sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.85f),
                        secondaryColor.copy(alpha = 0.65f),
                        CyberDarkBackground.copy(alpha = 0.95f)
                    ),
                    center = Offset(center.x - baseRadius * 0.25f, center.y - baseRadius * 0.25f),
                    radius = baseRadius
                ),
                radius = baseRadius * 0.85f,
                center = center
            )

            // Inner Core Border Stroke
            drawCircle(
                color = primaryColor.copy(alpha = 0.7f),
                radius = baseRadius * 0.85f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Center Icon Indicator
        val icon = when {
            isListening -> Icons.Filled.Stop
            isSpeaking -> Icons.Filled.VolumeUp
            else -> Icons.Filled.Mic
        }

        Icon(
            imageVector = icon,
            contentDescription = if (isListening) "Stop Listening" else "Voice Mic",
            tint = Color.White,
            modifier = Modifier.size(size * 0.28f)
        )
    }
}
