package io.github.acxxcxx.zecwear.wear.notification

import io.github.acxxcxx.zecwear.shared.TxDirection
import io.github.acxxcxx.zecwear.shared.WalletNetwork
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.shared.Zatoshi

/**
 * An "incoming payment" notification to show: how many payments arrived and, only when the user
 * allowed it and the watch can tell exactly which payment it was, the amount.
 */
data class IncomingNotice(
    val payments: Int,
    val amount: Zatoshi?,
    val unit: String,
)

/**
 * The notice for [current] after [previous], or null when nothing new arrived.
 *
 * The phone counts incoming transactions ([WalletSummary.incomingCount]) because only it sees
 * transaction ids; the watch notifies when the count goes up. There is no notice for the first
 * summary, for a summary without a count (schema version 1), or when the network changed (a
 * different account was imported).
 */
fun incomingNotice(
    previous: WalletSummary?,
    current: WalletSummary,
    showAmount: Boolean,
): IncomingNotice? {
    val before = previous?.takeIf { it.network == current.network }?.incomingCount
    val now = current.incomingCount
    val added = if (before != null && now != null) now - before else 0L
    if (previous == null || added <= 0L) return null
    val amount = if (showAmount && added == 1L) newIncomingAmount(previous, current) else null
    val unit = if (current.network == WalletNetwork.MAINNET) "ZEC" else "TAZ"
    return IncomingNotice(added.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), amount, unit)
}

/**
 * The amount of the single incoming transaction in [current] that [previous] did not show yet, or
 * null unless there is exactly one such candidate.
 *
 * A candidate is unmined or mined above the height [previous] was synced to. An unmined payment
 * [previous] already listed with the same amount is the same payment, now perhaps mined, and is
 * not a candidate. The recent list holds at most a few transactions, so the new one may be
 * missing; then there is no candidate and no amount, never a guess.
 */
internal fun newIncomingAmount(
    previous: WalletSummary,
    current: WalletSummary,
): Zatoshi? {
    val alreadySeen =
        previous.recent
            .filter { it.direction == TxDirection.INCOMING && it.minedHeight == null }
            .map { it.amount }
            .toMutableList()
    val candidates =
        current.recent
            .filter { it.direction == TxDirection.INCOMING }
            .filter { tx -> tx.minedHeight.let { it == null || it > previous.syncHeight } }
            .filterNot { alreadySeen.remove(it.amount) }
    return candidates.singleOrNull()?.amount
}
