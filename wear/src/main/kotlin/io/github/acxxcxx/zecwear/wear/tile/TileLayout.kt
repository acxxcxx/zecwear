package io.github.acxxcxx.zecwear.wear.tile

import android.content.Context
import android.text.format.DateUtils
import androidx.wear.protolayout.ActionBuilders.LoadAction
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.ModifiersBuilders.Background
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.ModifiersBuilders.Modifiers
import androidx.wear.protolayout.material.ChipColors
import androidx.wear.protolayout.material.CompactChip
import androidx.wear.protolayout.material.Text
import androidx.wear.protolayout.material.Typography
import androidx.wear.protolayout.material.layouts.PrimaryLayout
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.wear.R
import io.github.acxxcxx.zecwear.wear.RefreshResult
import io.github.acxxcxx.zecwear.wear.theme.ThemePalette

/** The colours of the chosen watch theme, resolved for protolayout. */
data class TileColors(
    val background: Int,
    val content: Int,
    val muted: Int,
    val button: Int,
    val buttonContent: Int,
)

fun ThemePalette.tileColors(context: Context) =
    TileColors(
        background = context.getColor(background),
        content = context.getColor(content),
        muted = context.getColor(muted),
        button = context.getColor(button),
        buttonContent = context.getColor(buttonContent),
    )

/** Everything one Tile frame shows. */
data class TileContent(
    val summary: WalletSummary?,
    val frame: TileFrame,
    val refresh: RefreshResult?,
    val serial: Long,
    val nowMillis: Long,
    val revealUntilMillis: Long?,
)

/**
 * One frame of the Tile: app name, the balance (hidden unless the frame is revealed), when the
 * phone last synced, and a refresh chip. Tapping the balance area shows or hides it.
 */
fun tileLayout(
    context: Context,
    device: DeviceParameters,
    colors: TileColors,
    content: TileContent,
): LayoutElement {
    val layout =
        PrimaryLayout
            .Builder(device)
            .setResponsiveContentInsetEnabled(true)
            .setPrimaryLabelTextContent(
                text(context, context.getString(R.string.app_name), Typography.TYPOGRAPHY_CAPTION1, colors.muted),
            ).setContent(balanceArea(context, colors, content))
            .setPrimaryChipContent(refreshChip(context, device, colors, content))
    content.summary?.let { layout.setSecondaryLabelTextContent(updatedLabel(context, colors, it, content)) }
    return Box
        .Builder()
        .setWidth(expand())
        .setHeight(expand())
        .setModifiers(
            Modifiers.Builder().setBackground(Background.Builder().setColor(argb(colors.background)).build()).build(),
        ).addContent(layout.build())
        .build()
}

private fun updatedLabel(
    context: Context,
    colors: TileColors,
    summary: WalletSummary,
    content: TileContent,
): LayoutElement {
    val updatedMillis = summary.updatedAtEpochSec * MILLIS_PER_SEC
    val sameDay = DateUtils.isToday(updatedMillis) || updatedMillis > content.nowMillis
    val flags = if (sameDay) DateUtils.FORMAT_SHOW_TIME else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
    val time = DateUtils.formatDateTime(context, updatedMillis, flags)
    return if (content.frame.stale) {
        text(context, context.getString(R.string.stale, time), Typography.TYPOGRAPHY_CAPTION2, colors.content)
    } else {
        text(context, context.getString(R.string.tile_updated_at, time), Typography.TYPOGRAPHY_CAPTION2, colors.muted)
    }
}

private fun refreshChip(
    context: Context,
    device: DeviceParameters,
    colors: TileColors,
    content: TileContent,
): LayoutElement {
    val label =
        when (content.refresh.takeIf { content.frame.showRefreshResult }) {
            null -> R.string.refresh
            RefreshResult.SENT -> R.string.tile_refresh_sent
            RefreshResult.NO_PHONE -> R.string.tile_refresh_no_phone
            RefreshResult.FAILED -> R.string.tile_refresh_failed
        }
    return CompactChip
        .Builder(context, context.getString(label), clickable(TileAction.REFRESH, content.serial), device)
        .setChipColors(ChipColors(colors.button, colors.buttonContent))
        .build()
}

internal fun clickable(
    action: TileAction,
    serial: Long,
): Clickable =
    Clickable
        .Builder()
        .setId(TileClicks.id(action, serial))
        .setOnClick(LoadAction.Builder().build())
        .build()

internal fun text(
    context: Context,
    value: String,
    typography: Int,
    color: Int,
): LayoutElement =
    Text
        .Builder(context, value)
        .setTypography(typography)
        .setColor(argb(color))
        .setMaxLines(2)
        .build()

private const val MILLIS_PER_SEC = 1_000L
