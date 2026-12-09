package io.github.acxxcxx.zecwear.wear.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.min

/**
 * The zecwear mark: an open ring with a dot in the gap at twelve o'clock. The ring echoes the
 * data freshness ring of the complication and Tile; the dot is the "now" marker. Drawn from plain
 * shapes so no logo file is shipped, and deliberately unlike any third-party logo.
 */
@Composable
fun RingEmblem(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val side = min(size.width, size.height)
        val center = Offset(size.width / 2f, size.height / 2f)
        val stroke = side * STROKE
        val radius = side * RADIUS
        drawArc(
            color = color,
            startAngle = TOP_DEGREES + GAP_HALF_DEGREES,
            sweepAngle = FULL_DEGREES - 2f * GAP_HALF_DEGREES,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawCircle(color, radius = side * DOT_RADIUS, center = Offset(center.x, center.y - radius))
    }
}

private const val STROKE = 0.1f
private const val RADIUS = 0.3f
private const val DOT_RADIUS = 0.055f
private const val TOP_DEGREES = -90f
private const val GAP_HALF_DEGREES = 35f
private const val FULL_DEGREES = 360f
