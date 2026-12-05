package io.github.acxxcxx.zecwear.wallet

import cash.z.ecc.android.sdk.model.AccountBalance
import cash.z.ecc.android.sdk.model.WalletBalance
import io.github.acxxcxx.zecwear.shared.Zatoshi
import kotlin.test.Test
import kotlin.test.assertEquals
import cash.z.ecc.android.sdk.model.Zatoshi as SdkZatoshi

class BalanceViewTest {
    private fun pool(
        available: Long = 0,
        changePending: Long = 0,
        valuePending: Long = 0,
        locked: Long = 0,
    ) = WalletBalance(
        available = SdkZatoshi(available),
        changePending = SdkZatoshi(changePending),
        valuePending = SdkZatoshi(valuePending),
        locked = SdkZatoshi(locked),
    )

    @Test
    fun `every pool counts toward the total`() {
        // Expected balances of the public testnet fixture used for the sync gate.
        val balance =
            AccountBalance(
                sapling = pool(available = 225_000),
                orchard = pool(),
                ironwood = pool(available = 995_000),
                unshielded = SdkZatoshi(100_000),
            ).toBalanceView()

        assertEquals(Zatoshi(1_320_000), balance.total)
        assertEquals(Zatoshi(1_320_000), balance.spendable)
        assertEquals(Zatoshi.ZERO, balance.pending)
        assertEquals(PoolTotals(Zatoshi.ZERO, Zatoshi(225_000), Zatoshi(995_000), Zatoshi(100_000)), balance.pools)
    }

    @Test
    fun `pending and locked value is kept, not dropped`() {
        val balance =
            AccountBalance(
                sapling = pool(available = 10, changePending = 20),
                orchard = pool(valuePending = 30),
                ironwood = pool(available = 40, locked = 50),
                unshielded = SdkZatoshi(0),
            ).toBalanceView()

        assertEquals(Zatoshi(50), balance.spendable)
        assertEquals(Zatoshi(100), balance.pending)
        assertEquals(Zatoshi(150), balance.total)
        assertEquals(Zatoshi(90), balance.pools.ironwood)
    }
}
