package io.github.acxxcxx.zecwear.wallet

import cash.z.ecc.android.sdk.model.AccountBalance
import cash.z.ecc.android.sdk.model.WalletBalance
import io.github.acxxcxx.zecwear.shared.Zatoshi

/**
 * Balance of the watched account, split the way the watch shows it, with a per-pool
 * breakdown for the phone.
 *
 * [spendable] is value that is confirmed and not committed to anything: shielded notes the
 * SDK reports as available plus transparent funds. [pending] is everything else the account
 * owns: change and received notes still waiting for confirmations, and notes locked by a
 * proposal.
 */
data class BalanceView(
    val spendable: Zatoshi,
    val pending: Zatoshi,
    val pools: PoolTotals,
) {
    val total: Zatoshi get() = spendable + pending
}

/** Everything the account owns in each pool, pending and locked value included. */
data class PoolTotals(
    val orchard: Zatoshi,
    val sapling: Zatoshi,
    val ironwood: Zatoshi,
    val transparent: Zatoshi,
)

/**
 * Folds every pool of an SDK [AccountBalance] into a [BalanceView].
 *
 * Nothing may be dropped. SDK 6.0.0 added the Ironwood pool, and the SDK leaves `locked`
 * out of its own totals, so both are added here explicitly.
 */
fun AccountBalance.toBalanceView(): BalanceView {
    val shielded = listOf(orchard, sapling, ironwood)
    val transparent = Zatoshi(unshielded.value)
    return BalanceView(
        spendable = shielded.fold(transparent) { sum, pool -> sum + pool.availableZat() },
        pending = shielded.fold(Zatoshi.ZERO) { sum, pool -> sum + pool.notYetAvailableZat() },
        pools =
            PoolTotals(
                orchard = orchard.ownedZat(),
                sapling = sapling.ownedZat(),
                ironwood = ironwood.ownedZat(),
                transparent = transparent,
            ),
    )
}

private fun WalletBalance.availableZat(): Zatoshi = Zatoshi(available.value)

private fun WalletBalance.notYetAvailableZat(): Zatoshi =
    Zatoshi(changePending.value) + Zatoshi(valuePending.value) + Zatoshi(locked.value)

private fun WalletBalance.ownedZat(): Zatoshi = availableZat() + notYetAvailableZat()
