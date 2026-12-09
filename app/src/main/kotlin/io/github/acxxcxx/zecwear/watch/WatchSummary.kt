package io.github.acxxcxx.zecwear.watch

import cash.z.ecc.android.sdk.Synchronizer
import cash.z.ecc.android.sdk.model.TransactionOverview
import cash.z.ecc.android.sdk.model.TransactionState
import cash.z.ecc.android.sdk.model.ZcashNetwork
import io.github.acxxcxx.zecwear.shared.RecentTx
import io.github.acxxcxx.zecwear.shared.TxDirection
import io.github.acxxcxx.zecwear.shared.WalletNetwork
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.shared.Zatoshi
import io.github.acxxcxx.zecwear.wallet.toBalanceView
import kotlinx.coroutines.flow.first

/**
 * Picks the transactions the watch shows: unmined ones first, then the most recently mined,
 * at most [WalletSummary.MAX_RECENT]. Expired transactions never reached the chain and are left out.
 */
fun selectRecent(rows: List<TxRow>): List<RecentTx> =
    rows
        .asSequence()
        .filterNot { it.expired }
        .sortedWith(compareBy<TxRow> { it.minedHeight != null }.thenByDescending { it.minedHeight })
        .take(WalletSummary.MAX_RECENT)
        .map { RecentTx(it.direction, it.amount, it.minedHeight) }
        .toList()

/**
 * How many incoming transactions the account has, expired ones left out. The watch notifies when
 * this goes up between two summaries; the count names no transaction.
 */
fun countIncoming(rows: List<TxRow>): Long = rows.count { it.direction == TxDirection.INCOMING && !it.expired }.toLong()

/** Maps an SDK transaction to a [TxRow]; the id, addresses and memos are dropped here. */
fun TransactionOverview.toTxRow(): TxRow =
    TxRow(
        direction = if (isSentTransaction) TxDirection.OUTGOING else TxDirection.INCOMING,
        amount = Zatoshi(netValue.value),
        minedHeight = minedHeight?.value,
        expired = transactionState == TransactionState.Expired,
    )

/**
 * Takes a snapshot of the watched account for the watch, or returns null while the balance or
 * the chain heights are still unknown.
 */
suspend fun Synchronizer.watchSummary(nowEpochSec: Long): WalletSummary? {
    val balance =
        walletBalances.value
            ?.values
            ?.firstOrNull()
            ?.toBalanceView()
    val scanned = fullyScannedHeight.value
    val tip = networkHeight.value
    if (balance == null || scanned == null || tip == null) return null
    val rows = allTransactions.first().map { it.toTxRow() }
    return WalletSummary(
        network = if (network == ZcashNetwork.Mainnet) WalletNetwork.MAINNET else WalletNetwork.TESTNET,
        spendable = balance.spendable,
        pending = balance.pending,
        syncHeight = scanned.value,
        networkHeight = tip.value,
        updatedAtEpochSec = nowEpochSec,
        recent = selectRecent(rows),
        incomingCount = countIncoming(rows),
    )
}
