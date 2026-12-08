package io.github.acxxcxx.zecwear.wear.tile

import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.degrees
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.Arc
import androidx.wear.protolayout.LayoutElementBuilders.ArcLine
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.ModifiersBuilders.Background
import androidx.wear.protolayout.ModifiersBuilders.Corner
import androidx.wear.protolayout.ModifiersBuilders.Modifiers
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicFloat
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInstant
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.ProgressIndicatorColors
import androidx.wear.protolayout.material3.circularProgressIndicator
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.wear.complication.FRESHNESS_RANGE_SEC
import java.time.Instant
import androidx.wear.protolayout.types.argb as layoutColor

/**
 * Fraction of the freshness window left at [nowEpochSec]: 1 right after a sync, 0 once the data is
 * out of date. The same scale as the complication ring.
 */
internal fun freshness(
    summary: WalletSummary,
    nowEpochSec: Long,
): Float {
    val age = (nowEpochSec - summary.updatedAtEpochSec).coerceAtLeast(0L)
    return (1f - age.toFloat() / FRESHNESS_RANGE_SEC).coerceIn(0f, 1f)
}

/**
 * A ring along the screen edge that empties as the data ages, with a gap at the bottom for the
 * refresh button. The watch clock drives it while the Tile is on screen; renderers without dynamic
 * values show the level at the time the frame was built.
 */
internal fun MaterialScope.freshnessRing(
    colors: TileColors,
    summary: WalletSummary,
    nowMillis: Long,
): LayoutElement {
    val ageSec =
        DynamicInstant
            .withSecondsPrecision(Instant.ofEpochSecond(summary.updatedAtEpochSec))
            .durationUntil(DynamicInstant.platformTimeWithSecondsPrecision())
            .toIntSeconds()
            .asFloat()
    val left = DynamicFloat.constant(1f).minus(ageSec.div(FRESHNESS_RANGE_SEC.toFloat()))
    val clamped = DynamicFloat.onCondition(left.lt(0f)).use(0f).elseUse(left)
    return circularProgressIndicator(
        staticProgress = freshness(summary, nowMillis / MILLIS_PER_SEC),
        dynamicProgress = clamped,
        startAngleDegrees = -RING_HALF_DEGREES,
        endAngleDegrees = RING_HALF_DEGREES,
        strokeWidth = RING_STROKE_DP,
        colors = ProgressIndicatorColors(colors.button.layoutColor, colors.tint.layoutColor),
        // An explicit screen size: renderers without dashed arcs ignore expand() and draw it small.
        size = dp(deviceConfiguration.screenWidthDp.toFloat()),
    )
}

/**
 * The zecwear mark at title size: an open ring with a dot in the gap at twelve o'clock, drawn from
 * an arc and a circle so no image resource is needed.
 */
internal fun ringMark(colors: TileColors): LayoutElement {
    val ring =
        Arc
            .Builder()
            .setAnchorAngle(degrees(BOTTOM_DEGREES))
            .setAnchorType(LayoutElementBuilders.ARC_ANCHOR_CENTER)
            .addContent(
                ArcLine
                    .Builder()
                    .setLength(degrees(MARK_ARC_DEGREES))
                    .setThickness(dp(MARK_STROKE_DP))
                    .setColor(argb(colors.content))
                    .build(),
            ).build()
    val dot =
        Box
            .Builder()
            .setWidth(dp(MARK_STROKE_DP))
            .setHeight(dp(MARK_STROKE_DP))
            .setModifiers(
                Modifiers
                    .Builder()
                    .setBackground(
                        Background
                            .Builder()
                            .setColor(argb(colors.content))
                            .setCorner(Corner.Builder().setRadius(dp(MARK_STROKE_DP / 2f)).build())
                            .build(),
                    ).build(),
            ).build()
    return Box
        .Builder()
        .setWidth(dp(MARK_DP))
        .setHeight(dp(MARK_DP))
        .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_TOP)
        .addContent(ring)
        .addContent(dot)
        .build()
}

private const val MILLIS_PER_SEC = 1_000L
private const val RING_HALF_DEGREES = 140f
private const val RING_STROKE_DP = 4f
private const val BOTTOM_DEGREES = 180f
private const val MARK_ARC_DEGREES = 280f
private const val MARK_STROKE_DP = 2.5f
private const val MARK_DP = 14f
