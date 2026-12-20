package com.raphael.assistant.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raphael.assistant.ui.theme.*
import kotlin.math.min

/**
 * Animated Raphael sigil: concentric rings + rotating diamond geometry + glowing core.
 * Original design (not a copy of any trademarked logo).
 */
@Composable
fun RaphaelCore(
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    active: Boolean = false,
    listening: Boolean = false,
    status: String = "READY"
) {
    val infinite = rememberInfiniteTransition(label = "core")
    val rotation by infinite.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing)),
        label = "rot"
    )
    val rotationSlow by infinite.animateFloat(
        initialValue = 360f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(34000, easing = LinearEasing)),
        label = "rot2"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.85f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val glow by infinite.animateFloat(
        initialValue = 0.25f, targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val scan by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "scan"
    )

    val activeBoost = if (active) 1f else 0.35f
    val listenColor = if (listening) RaphaelGoldBright else RaphaelGold

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        // ambient glow
        Box(
            Modifier
                .size(size * 0.72f)
                .blur(28.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            listenColor.copy(alpha = (0.35f + glow * 0.25f) * activeBoost),
                            RaphaelGreenGlow.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
        )

        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = min(this.size.width, this.size.height) / 2f

            // outer cosmic ring
            drawCircle(
                color = RaphaelGold.copy(alpha = 0.18f),
                radius = r * 0.96f,
                center = c,
                style = Stroke(width = 1.5f)
            )
            drawCircle(
                color = RaphaelGold.copy(alpha = 0.10f),
                radius = r * 0.88f,
                center = c,
                style = Stroke(width = 1f)
            )

            // rotating dashed ring
            rotate(rotation, c) {
                val dashCount = 72
                for (i in 0 until dashCount) {
                    val a = (i / dashCount.toFloat()) * 360f
                    val len = if (i % 6 == 0) r * 0.08f else r * 0.035f
                    val alpha = if (i % 6 == 0) 0.75f else 0.22f
                    val rad = Math.toRadians(a.toDouble())
                    val x1 = c.x + kotlin.math.cos(rad).toFloat() * (r * 0.92f)
                    val y1 = c.y + kotlin.math.sin(rad).toFloat() * (r * 0.92f)
                    val x2 = c.x + kotlin.math.cos(rad).toFloat() * (r * 0.92f - len)
                    val y2 = c.y + kotlin.math.sin(rad).toFloat() * (r * 0.92f - len)
                    drawLine(RaphaelGold.copy(alpha = alpha), Offset(x1, y1), Offset(x2, y2), strokeWidth = if (i % 6 == 0) 2f else 1f)
                }
            }

            // concentric circles
            listOf(0.74f, 0.58f, 0.42f).forEachIndexed { idx, f ->
                drawCircle(
                    color = RaphaelGold.copy(alpha = 0.10f + (2 - idx) * 0.05f),
                    radius = r * f,
                    center = c,
                    style = Stroke(width = if (idx == 0) 1.2f else 0.8f)
                )
            }

            // main diamond
            fun diamond(rad: Float): Path = Path().apply {
                moveTo(c.x, c.y - rad)
                lineTo(c.x + rad, c.y)
                lineTo(c.x, c.y + rad)
                lineTo(c.x - rad, c.y)
                close()
            }

            rotate(rotationSlow * 0.15f, c) {
                drawPath(diamond(r * 0.70f), RaphaelGold.copy(alpha = 0.85f), style = Stroke(2.2f))
                drawPath(diamond(r * 0.52f), RaphaelGoldBright.copy(alpha = 0.35f), style = Stroke(1.2f))
                drawPath(diamond(r * 0.34f), RaphaelGold.copy(alpha = 0.55f), style = Stroke(1.4f))
            }

            // cross axes
            drawLine(RaphaelGold.copy(alpha = 0.25f), Offset(c.x, c.y - r * 0.70f), Offset(c.x, c.y + r * 0.70f), 1f)
            drawLine(RaphaelGold.copy(alpha = 0.25f), Offset(c.x - r * 0.70f, c.y), Offset(c.x + r * 0.70f, c.y), 1f)

            // inner rotating triangle accents
            rotate(rotation, c) {
                val tri = Path().apply {
                    moveTo(c.x, c.y - r * 0.46f)
                    lineTo(c.x + r * 0.18f, c.y - r * 0.18f)
                    lineTo(c.x - r * 0.18f, c.y - r * 0.18f)
                    close()
                }
                drawPath(tri, RaphaelGold.copy(alpha = 0.18f), style = Stroke(1f))
                rotate(180f, c) { drawPath(tri, RaphaelGold.copy(alpha = 0.18f), style = Stroke(1f)) }
            }

            // scan arc
            rotate(scan * 360f, c) {
                drawLine(
                    brush = Brush.linearGradient(listOf(Color.Transparent, listenColor.copy(alpha = 0.9f))),
                    start = Offset(c.x, c.y),
                    end = Offset(c.x, c.y - r * 0.72f),
                    strokeWidth = 2f
                )
            }

            // core
            val coreR = r * 0.16f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(RaphaelIvory.copy(alpha = 0.95f), listenColor, RaphaelGoldDeep.copy(alpha = 0.2f)),
                    center = c,
                    radius = coreR * 1.6f
                ),
                radius = coreR,
                center = c
            )
            drawCircle(listenColor.copy(alpha = 0.9f), radius = coreR, center = c, style = Stroke(1.5f))
            drawCircle(RaphaelGoldBright.copy(alpha = 0.25f), radius = coreR * 1.9f, center = c, style = Stroke(1f))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)) {
            Text("RAPHAEL", color = RaphaelGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 4.sp)
            Text(status, color = RaphaelTextMuted, fontSize = 8.sp, letterSpacing = 2.sp)
        }
    }
}
