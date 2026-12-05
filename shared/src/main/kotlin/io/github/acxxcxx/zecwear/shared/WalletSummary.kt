package io.github.acxxcxx.zecwear.shared

/** Network the watched account belongs to. */
enum class WalletNetwork { TESTNET, MAINNET }

/** Direction of a transaction relative to the watched account. */
enum class TxDirection { INCOMING, OUTGOING }

/**
 * A recent transaction as the watch may see it.
 *
 * Deliberately carries no address, memo, or transaction id: the watch only
 * needs to show that funds moved, not where they went.
 */
data class RecentTx(
    val direction: TxDirection,
    val amount: Zatoshi,
    val minedHeight: Long?,
)

/**
 * Everything the phone shares with the watch about the watched account.
 *
 * This is the only wallet data that leaves the phone. Keys, addresses, memos,
 * and transaction ids must never be added here.
 */
data class WalletSummary(
    val network: WalletNetwork,
    val spendable: Zatoshi,
    val pending: Zatoshi,
    val syncHeight: Long,
    val networkHeight: Long,
    val updatedAtEpochSec: Long,
    val recent: List<RecentTx>,
) {
    init {
        require(recent.size <= MAX_RECENT) { "at most $MAX_RECENT recent transactions" }
    }

    val total: Zatoshi get() = spendable + pending

    companion object {
        const val SCHEMA_VERSION: Int = 1
        const val MAX_RECENT: Int = 5
    }
}
