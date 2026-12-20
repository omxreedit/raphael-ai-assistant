package com.raphael.assistant.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raphael.assistant.ui.theme.*

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = RaphaelSurface.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, RaphaelBorder),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            if (title != null || action != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, color = RaphaelGold)
                        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = RaphaelTextMuted)
                    }
                    action?.invoke()
                }
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
fun GoldButton(onClick: () -> Unit, text: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = RaphaelGold, contentColor = Color.Black, disabledContainerColor = RaphaelGoldMuted),
        shape = RoundedCornerShape(12.dp)
    ) { Text(text, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun GhostButton(onClick: () -> Unit, text: String, modifier: Modifier = Modifier, danger: Boolean = false) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        border = BorderStroke(1.dp, if (danger) RaphaelDanger.copy(alpha = 0.7f) else RaphaelBorderStrong),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (danger) RaphaelDanger else RaphaelGold),
        shape = RoundedCornerShape(12.dp)
    ) { Text(text) }
}

@Composable
fun StatusPill(text: String, color: Color = RaphaelGold) {
    Box(
        Modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, color = color, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun CosmicBackground(modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(
                Brush.linearGradient(
                    listOf(RaphaelBlack, RaphaelGreenDark, RaphaelBlack)
                )
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(RaphaelGold.copy(alpha = 0.08f), Color.Transparent),
                        radius = 900f
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(RaphaelGreenGlow.copy(alpha = 0.35f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(1200f, 700f),
                        radius = 900f
                    )
                )
        )
    }
}
