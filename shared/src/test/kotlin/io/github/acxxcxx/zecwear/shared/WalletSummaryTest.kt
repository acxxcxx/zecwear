package io.github.acxxcxx.zecwear.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class WalletSummaryTest {
    private fun summary(recent: List<RecentTx> = emptyList()) =
        WalletSummary(
            network = WalletNetwork.TESTNET,
            spendable = Zatoshi(150_000_000),
            pending = Zatoshi(50_000_000),
            syncHeight = 100,
            networkHeight = 101,
            updatedAtEpochSec = 1_700_000_000,
            recent = recent,
        )

    @Test
    fun totalIsSpendablePlusPending() {
        assertEquals(Zatoshi(200_000_000), summary().total)
    }

    @Test
    fun limitsRecentTransactions() {
        val tx = RecentTx(TxDirection.INCOMING, Zatoshi(1), minedHeight = 1)
        summary(List(WalletSummary.MAX_RECENT) { tx })
        assertFailsWith<IllegalArgumentException> { summary(List(WalletSummary.MAX_RECENT + 1) { tx }) }
    }

    @Test
    fun sharedModelsCarryNoSensitiveFields() {
        val forbidden = listOf("address", "memo", "txid", "key", "seed", "ufvk")
        val fields =
            (WalletSummary::class.java.declaredFields + RecentTx::class.java.declaredFields)
                .map { it.name.lowercase() }
        for (name in fields) {
            assertTrue(forbidden.none { name.contains(it) }, "sensitive-looking field: $name")
        }
    }
}
