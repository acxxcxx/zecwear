package io.github.acxxcxx.zecwear.wear.complication

import io.github.acxxcxx.zecwear.shared.WalletNetwork
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.wear.STALE_AFTER_SEC

/**
 * What the complication shows. It sits on the watch face, where anyone can glance at it and no
 * tap can hide it again, so it never carries an amount: only how fresh the phone's data is.
 */
sealed interface ComplicationState {
    /** The phone has not sent a summary yet. */
    data object NoData : ComplicationState

    /** Data younger than [STALE_AFTER_SEC]. [secondsLeft] counts down to that limit and fills the ring. */
    data class Fresh(
        val unit: String,
        val secondsLeft: Long,
    ) : ComplicationState

    /** Data at or past the out-of-date limit, the same rule as the Tile and the watch app. */
    data class Stale(
        val unit: String,
    ) : ComplicationState
}

/**
 * The text written inside the ring: the network unit, or [NO_DATA_LABEL] before the first summary.
 * Never empty: the system rejects a ranged-value complication with no text, title or image, and
 * the provider process would crash on every update.
 */
fun ComplicationState.label(): String =
    when (this) {
        ComplicationState.NoData -> NO_DATA_LABEL
        is ComplicationState.Stale -> unit
        is ComplicationState.Fresh -> unit
    }

/** Shown before the phone has sent anything; reads as "nothing yet", never as an amount. */
const val NO_DATA_LABEL: String = "--"

/** Upper end of the ring: full means "just synced", empty means out of date. */
const val FRESHNESS_RANGE_SEC: Long = STALE_AFTER_SEC

/** The state for [summary] seen at [nowEpochSec]. A watch clock behind the phone counts as fresh. */
fun complicationState(
    summary: WalletSummary?,
    nowEpochSec: Long,
): ComplicationState {
    if (summary == null) return ComplicationState.NoData
    val unit = if (summary.network == WalletNetwork.MAINNET) "ZEC" else "TAZ"
    val age = (nowEpochSec - summary.updatedAtEpochSec).coerceAtLeast(0L)
    return if (age >= STALE_AFTER_SEC) {
        ComplicationState.Stale(unit)
    } else {
        ComplicationState.Fresh(unit, STALE_AFTER_SEC - age)
    }
}
