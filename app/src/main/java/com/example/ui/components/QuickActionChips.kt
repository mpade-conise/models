package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberDarkCard
import com.example.ui.theme.CyberDarkCardBorder
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary

data class QuickActionItem(
    val title: String,
    val command: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun QuickActionChips(
    onActionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val actions = listOf(
        QuickActionItem("Flashlight", "Toggle flashlight", Icons.Filled.FlashlightOn, NeonAmber),
        QuickActionItem("Timer 5m", "Set timer for 5 minutes", Icons.Filled.Timer, NeonCyan),
        QuickActionItem("Camera", "Open camera", Icons.Filled.CameraAlt, CyberMagenta),
        QuickActionItem("15% of 85", "What is 15% of 85?", Icons.Filled.Calculate, NeonGreen),
        QuickActionItem("Play Music", "Play music", Icons.Filled.MusicNote, NeonPurple),
        QuickActionItem("Call Dialer", "Call", Icons.Filled.Phone, ElectricBlue),
        QuickActionItem("Battery Info", "What is my battery level?", Icons.Filled.Timer, NeonCyan),
        QuickActionItem("Help", "Help", Icons.Filled.QuestionMark, TextPrimary)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        actions.forEach { action ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .background(
                        color = CyberDarkCard.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(action.tint.copy(alpha = 0.4f), CyberDarkCardBorder)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onActionClick(action.command) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("quick_action_${action.title}")
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = action.title,
                    tint = action.tint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = action.title,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
