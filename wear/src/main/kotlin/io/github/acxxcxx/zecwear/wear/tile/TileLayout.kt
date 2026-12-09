package io.github.acxxcxx.zecwear.wear.tile

import android.content.Context
import android.text.format.DateUtils
import androidx.wear.protolayout.ActionBuilders.LoadAction
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.Row
import androidx.wear.protolayout.LayoutElementBuilders.Spacer
import androidx.wear.protolayout.ModifiersBuilders.Background
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.ModifiersBuilders.Corner
import androidx.wear.protolayout.ModifiersBuilders.Modifiers
import androidx.wear.protolayout.material3.ButtonColors
import androidx.wear.protolayout.material3.ColorScheme
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.types.layoutString
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.wear.R
import io.github.acxxcxx.zecwear.wear.RefreshResult
import io.github.acxxcxx.zecwear.wear.theme.ThemePalette
import androidx.wear.protolayout.types.argb as layoutColor

/** The colours of the chosen watch theme, resolved for protolayout. */
data class TileColors(
    val background: Int,
    val content: Int,
    val muted: Int,
    val button: Int,
    val buttonContent: Int,
    val tint: Int,
)

fun ThemePalette.tileColors(context: Context) =
    TileColors(
        background = context.getColor(background),
        content = context.getColor(content),
        muted = context.getColor(muted),
        button = context.getColor(button),
        buttonContent = context.getColor(buttonContent),
        tint = context.getColor(emblem),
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
 * One frame of the Tile: the zecwear mark and name, the balance card (hidden unless the frame is
 * revealed), a status dot with the time of the last sync, and a refresh button along the bottom
 * edge. A ring along the screen edge shows how fresh the data is, like the complication.
 *
 * Colours come from the watch theme, never from the system's dynamic colours, so the Tile matches
 * the app.
 */
fun tileLayout(
    context: Context,
    device: DeviceParameters,
    colors: TileColors,
    content: TileContent,
): LayoutElement =
    materialScope(context, device, allowDynamicTheme = false, defaultColorScheme = colors.scheme()) {
        val layout =
            primaryLayout(
                titleSlot = { titleRow(context, colors) },
                mainSlot = { mainColumn(context, colors, content) },
                bottomSlot = { refreshButton(context, colors, content) },
            )
        val root =
            Box
                .Builder()
                .setWidth(expand())
                .setHeight(expand())
                .setModifiers(
                    Modifiers
                        .Builder()
                        .setBackground(Background.Builder().setColor(argb(colors.background)).build())
                        .build(),
                )
        content.summary?.let { root.addContent(freshnessRing(colors, it, content.nowMillis)) }
        root.addContent(layout).build()
    }

private fun TileColors.scheme() =
    ColorScheme(
        primary = button.layoutColor,
        onPrimary = buttonContent.layoutColor,
        background = background.layoutColor,
        onBackground = content.layoutColor,
        onSurface = content.layoutColor,
        onSurfaceVariant = muted.layoutColor,
    )

private fun MaterialScope.titleRow(
    context: Context,
    colors: TileColors,
): LayoutElement =
    Row
        .Builder()
        .addContent(ringMark(colors))
        .addContent(Spacer.Builder().setWidth(dp(TITLE_GAP_DP)).build())
        .addContent(label(context.getString(R.string.app_name), Typography.LABEL_MEDIUM, colors.content))
        .build()

/** The balance card with the status line under it (an edge button leaves no label slot). */
private fun MaterialScope.mainColumn(
    context: Context,
    colors: TileColors,
    content: TileContent,
): LayoutElement {
    val column = Column.Builder().setWidth(expand()).addContent(balanceCard(context, colors, content))
    content.summary?.let {
        column.addContent(Spacer.Builder().setHeight(dp(STATUS_TOP_DP)).build())
        column.addContent(statusRow(context, colors, it, content))
    }
    return column.build()
}

private fun MaterialScope.statusRow(
    context: Context,
    colors: TileColors,
    summary: WalletSummary,
    content: TileContent,
): LayoutElement {
    val updatedMillis = summary.updatedAtEpochSec * MILLIS_PER_SEC
    val sameDay = DateUtils.isToday(updatedMillis) || updatedMillis > content.nowMillis
    val flags = if (sameDay) DateUtils.FORMAT_SHOW_TIME else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
    val time = DateUtils.formatDateTime(context, updatedMillis, flags)
    val stale = content.frame.stale
    val line =
        if (stale) {
            label(context.getString(R.string.stale, time), Typography.LABEL_SMALL, colors.content)
        } else {
            label(context.getString(R.string.tile_updated_at, time), Typography.LABEL_SMALL, colors.muted)
        }
    return Row
        .Builder()
        .addContent(
            statusDot(if (stale) context.getColor(R.color.status_stale) else context.getColor(R.color.status_fresh)),
        ).addContent(Spacer.Builder().setWidth(dp(STATUS_GAP_DP)).build())
        .addContent(line)
        .build()
}

private fun statusDot(color: Int): LayoutElement =
    Box
        .Builder()
        .setWidth(dp(DOT_DP))
        .setHeight(dp(DOT_DP))
        .setModifiers(
            Modifiers
                .Builder()
                .setBackground(
                    Background
                        .Builder()
                        .setColor(argb(color))
                        .setCorner(Corner.Builder().setRadius(dp(DOT_DP / 2f)).build())
                        .build(),
                ).build(),
        ).build()

private fun MaterialScope.refreshButton(
    context: Context,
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
    return textEdgeButton(
        onClick = clickable(TileAction.REFRESH, content.serial),
        colors =
            ButtonColors(
                containerColor = colors.button.layoutColor,
                iconColor = colors.buttonContent.layoutColor,
                labelColor = colors.buttonContent.layoutColor,
            ),
    ) { text(context.getString(label).layoutString) }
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

/** Text in the given style and colour, at most two lines. */
internal fun MaterialScope.label(
    value: String,
    typography: Int,
    color: Int,
): LayoutElement = text(value.layoutString, typography = typography, color = color.layoutColor, maxLines = 2)

private const val MILLIS_PER_SEC = 1_000L
private const val TITLE_GAP_DP = 4f
private const val STATUS_GAP_DP = 4f
private const val DOT_DP = 6f
private const val STATUS_TOP_DP = 6f
