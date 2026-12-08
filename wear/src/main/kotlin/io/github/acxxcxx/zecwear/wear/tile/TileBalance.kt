package io.github.acxxcxx.zecwear.wear.tile

import android.content.Context
import androidx.annotation.OptIn
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.ModifiersBuilders.Background
import androidx.wear.protolayout.ModifiersBuilders.Corner
import androidx.wear.protolayout.ModifiersBuilders.Modifiers
import androidx.wear.protolayout.ModifiersBuilders.Padding
import androidx.wear.protolayout.ModifiersBuilders.Semantics
import androidx.wear.protolayout.TypeBuilders.BoolProp
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicBool
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInstant
import androidx.wear.protolayout.expression.ProtoLayoutExperimental
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import io.github.acxxcxx.zecwear.shared.WalletNetwork
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.wear.R
import java.time.Instant

/**
 * The balance card of a Tile frame: "waiting for phone", a masked amount with "tap to show", or
 * the revealed balance. Tapping it shows or hides the balance.
 *
 * The renderer does not switch timeline frames while the Tile stays on screen, so a revealed
 * frame carries both states and the watch clock picks one each second. A renderer without
 * dynamic values uses the static value, and the next timeline frame hides the balance once the
 * Tile is shown again.
 */
internal fun MaterialScope.balanceCard(
    context: Context,
    colors: TileColors,
    content: TileContent,
): LayoutElement {
    val summary = content.summary
    val revealUntil = content.revealUntilMillis
    val inner =
        when {
            summary == null -> {
                label(context.getString(R.string.waiting_for_phone), Typography.TITLE_SMALL, colors.content)
            }

            !content.frame.revealed || revealUntil == null -> {
                hiddenBalance(context, colors, summary, content.serial, null)
            }

            else -> {
                val secondsLeft =
                    DynamicInstant
                        .platformTimeWithSecondsPrecision()
                        .durationUntil(DynamicInstant.withSecondsPrecision(Instant.ofEpochMilli(revealUntil)))
                        .toIntSeconds()
                Box
                    .Builder()
                    .addContent(
                        revealedBalance(
                            context,
                            colors,
                            summary,
                            content.serial,
                            visibleWhile(true, secondsLeft.gt(0)),
                        ),
                    ).addContent(
                        hiddenBalance(
                            context,
                            colors,
                            summary,
                            content.serial,
                            visibleWhile(false, secondsLeft.lte(0)),
                        ),
                    ).build()
            }
        }
    return Box
        .Builder()
        .setWidth(expand())
        .setModifiers(
            Modifiers
                .Builder()
                .setBackground(
                    Background
                        .Builder()
                        .setColor(argb(colors.tint))
                        .setCorner(Corner.Builder().setRadius(dp(CARD_RADIUS_DP)).build())
                        .build(),
                ).setPadding(Padding.Builder().setAll(dp(CARD_PADDING_DP)).build())
                .build(),
        ).addContent(inner)
        .build()
}

private fun visibleWhile(
    static: Boolean,
    dynamic: DynamicBool,
): BoolProp = BoolProp.Builder(static).setDynamicValue(dynamic).build()

private fun unitOf(summary: WalletSummary) = if (summary.network == WalletNetwork.MAINNET) "ZEC" else "TAZ"

private fun MaterialScope.revealedBalance(
    context: Context,
    colors: TileColors,
    summary: WalletSummary,
    serial: Long,
    visible: BoolProp,
): LayoutElement {
    val unit = unitOf(summary)
    val column = Column.Builder()
    column.addContent(label(context.getString(R.string.spendable), Typography.LABEL_SMALL, colors.muted))
    column.addContent(label("${summary.spendable.toZecString()} $unit", Typography.TITLE_MEDIUM, colors.content))
    if (summary.pending.value > 0L) {
        column.addContent(
            label(
                context.getString(R.string.pending_amount, summary.pending.toZecString(), unit),
                Typography.LABEL_SMALL,
                colors.muted,
            ),
        )
    }
    val description = context.getString(R.string.revealed_description, summary.spendable.toZecString(), unit)
    return column.setModifiers(balanceModifiers(TileAction.HIDE, serial, description, visible)).build()
}

private fun MaterialScope.hiddenBalance(
    context: Context,
    colors: TileColors,
    summary: WalletSummary,
    serial: Long,
    visible: BoolProp?,
): LayoutElement =
    Column
        .Builder()
        .addContent(
            label(context.getString(R.string.tile_masked, unitOf(summary)), Typography.TITLE_MEDIUM, colors.content),
        ).addContent(label(context.getString(R.string.tap_to_show), Typography.LABEL_SMALL, colors.muted))
        .setModifiers(balanceModifiers(TileAction.SHOW, serial, context.getString(R.string.tap_to_show), visible))
        .build()

// Visibility is still marked experimental in protolayout 1.4; it is the only way to hide the
// balance while the Tile stays on screen. Renderers without it use the static value.
@OptIn(ProtoLayoutExperimental::class)
private fun balanceModifiers(
    action: TileAction,
    serial: Long,
    description: String,
    visible: BoolProp?,
): Modifiers {
    val modifiers =
        Modifiers
            .Builder()
            .setClickable(clickable(action, serial))
            .setSemantics(Semantics.Builder().setContentDescription(description).build())
    visible?.let { modifiers.setVisible(it) }
    return modifiers.build()
}

private const val CARD_RADIUS_DP = 18f
private const val CARD_PADDING_DP = 8f
