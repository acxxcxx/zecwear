package io.github.acxxcxx.zecwear.wear.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.min

/**
 * A ring with a Z and short bars above and below it, drawn from simple shapes so no logo file is
 * shipped. Used as a faint background mark.
 */
@Composable
fun ZEmblem(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val side = min(size.width, size.height)
        val center = Offset(size.width / 2f, size.height / 2f)
        val ring = side * RING_WIDTH
        drawCircle(
            color = color,
            radius = side / 2f - ring / 2f,
            center = center,
            style = Stroke(width = ring),
        )

        val half = side * Z_HALF_WIDTH
        val bar = side * BAR_HEIGHT
        val top = center.y - side * Z_HALF_HEIGHT
        val bottom = center.y + side * Z_HALF_HEIGHT
        val left = center.x - half
        val right = center.x + half
        val slant = side * SLANT_WIDTH
        val z =
            Path().apply {
                moveTo(left, top)
                lineTo(right, top)
                lineTo(right, top + bar)
                lineTo(left + slant, bottom - bar)
                lineTo(right, bottom - bar)
                lineTo(right, bottom)
                lineTo(left, bottom)
                lineTo(left, bottom - bar)
                lineTo(right - slant, top + bar)
                lineTo(left, top + bar)
                close()
            }
        drawPath(z, color = color)

        val tick = Size(side * TICK_WIDTH, side * TICK_HEIGHT)
        drawRect(color, Offset(center.x - tick.width / 2f, top - tick.height), tick)
        drawRect(color, Offset(center.x - tick.width / 2f, bottom), tick)
    }
}

private const val RING_WIDTH = 0.08f
private const val Z_HALF_WIDTH = 0.2f
private const val Z_HALF_HEIGHT = 0.22f
private const val BAR_HEIGHT = 0.09f
private const val SLANT_WIDTH = 0.11f
private const val TICK_WIDTH = 0.07f
private const val TICK_HEIGHT = 0.08f
