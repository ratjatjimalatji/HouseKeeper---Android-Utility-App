package de.yanneckreiss.mlkittutorial.gas.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme

/** Drawing height of a mini cylinder: the full drawing (190/225/265/305 dp) at the prototype's 0.157 scale. */
internal fun miniCylinderHeight(sizeKg: Int): Dp = when (sizeKg) {
    4 -> 30.dp
    9 -> 35.dp
    14 -> 42.dp
    48 -> 48.dp
    else -> 35.dp
}

/**
 * Small cylinder for list rows (prototype `.cyl-mini`, 34 × 52 dp slot): the cylinder in its
 * real colour, its height by size, filled to [level] with the empty part faded and a dashed
 * line at the projected level. Decorative: describe it in the row text.
 */
@Composable
fun MiniGasCylinder(color: Color, sizeKg: Int, level: Double, modifier: Modifier = Modifier) {
    val h = miniCylinderHeight(sizeKg)
    val w = if (sizeKg >= 48) 24.dp else 20.dp
    Box(modifier.size(34.dp, 52.dp), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.size(w, h)) {
            val valveH = size.height * 0.12f
            val collarH = size.height * 0.14f
            val bodyTop = valveH + collarH * 0.6f
            val bodyH = size.height - bodyTop
            val r = size.width * 0.32f
            // Valve and collar
            drawRect(Color(0xFF9AA3AA), Offset(size.width * 0.38f, 0f), Size(size.width * 0.24f, valveH))
            drawRoundRect(color, Offset(size.width * 0.18f, valveH), Size(size.width * 0.64f, collarH), CornerRadius(2.dp.toPx()))
            // Empty part, faded
            drawRoundRect(color.copy(alpha = 0.25f), Offset(0f, bodyTop), Size(size.width, bodyH), CornerRadius(r))
            // Gas left, from the bottom up
            val fillTop = bodyTop + bodyH * (1f - level.toFloat().coerceIn(0f, 1f))
            clipRect(top = fillTop) {
                drawRoundRect(color, Offset(0f, bodyTop), Size(size.width, bodyH), CornerRadius(r))
            }
            if (level in 0.0..0.999) {
                drawLine(
                    Color(0xFF15191C).copy(alpha = 0.55f),
                    Offset(0f, fillTop),
                    Offset(size.width, fillTop),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx())),
                )
            }
        }
    }
}

/** memory.md › Gas: under 5 days Danger, under 10 Electricity amber (as warning text), otherwise Success. */
@Composable
internal fun gasDaysLeftColor(daysLeft: Int): Color = when {
    daysLeft < 5 -> HkTheme.colors.danger
    daysLeft < 10 -> HkTheme.colors.warning
    else -> HkTheme.colors.success
}
