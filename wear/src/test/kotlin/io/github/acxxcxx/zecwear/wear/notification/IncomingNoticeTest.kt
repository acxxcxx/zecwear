package io.github.acxxcxx.zecwear.wear.notification

import io.github.acxxcxx.zecwear.shared.RecentTx
import io.github.acxxcxx.zecwear.shared.TxDirection
import io.github.acxxcxx.zecwear.shared.WalletNetwork
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.shared.Zatoshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IncomingNoticeTest {
    private fun summary(
        incoming: Long?,
        recent: List<RecentTx> = emptyList(),
        syncHeight: Long = 1_000L,
        network: WalletNetwork = WalletNetwork.TESTNET,
    ) = WalletSummary(
        network = network,
        spendable = Zatoshi(500_000),
        pending = Zatoshi(0),
        syncHeight = syncHeight,
        networkHeight = syncHeight,
        updatedAtEpochSec = 1_800_000_000L,
        recent = recent,
        incomingCount = incoming,
    )

    private fun incoming(
        amount: Long,
        height: Long?,
    ) = RecentTx(TxDirection.INCOMING, Zatoshi(amount), height)

    @Test
    fun `first summary after install never notifies`() {
        assertNull(incomingNotice(null, summary(5), showAmount = true))
    }

    @Test
    fun `no notice when the count stays or drops`() {
        assertNull(incomingNotice(summary(3), summary(3), showAmount = false))
        assertNull(incomingNotice(summary(3), summary(2), showAmount = false))
    }

    @Test
    fun `no notice without a count on either side`() {
        assertNull(incomingNotice(summary(null), summary(4), showAmount = false))
        assertNull(incomingNotice(summary(3), summary(null), showAmount = false))
    }

    @Test
    fun `no notice when another network's account was imported`() {
        assertNull(incomingNotice(summary(1), summary(9, network = WalletNetwork.MAINNET), showAmount = false))
    }

    @Test
    fun `amount is hidden unless the user allowed it`() {
        val after = summary(4, listOf(incoming(225_000, null)))
        assertEquals(IncomingNotice(1, null, "TAZ"), incomingNotice(summary(3), after, showAmount = false))
        assertEquals(IncomingNotice(1, Zatoshi(225_000), "TAZ"), incomingNotice(summary(3), after, showAmount = true))
    }

    @Test
    fun `several payments show a count and no amount`() {
        val after = summary(5, listOf(incoming(1, null), incoming(2, 1_001L)))
        assertEquals(IncomingNotice(2, null, "TAZ"), incomingNotice(summary(3), after, showAmount = true))
    }

    @Test
    fun `a payment that was unmined before is not taken for the new one`() {
        val before = summary(3, listOf(incoming(700, null)))
        val after = summary(4, listOf(incoming(225_000, null), incoming(700, 1_002L)), syncHeight = 1_010L)
        assertEquals(Zatoshi(225_000), incomingNotice(before, after, showAmount = true)?.amount)
    }

    @Test
    fun `no amount when the new payment cannot be told apart`() {
        // Two candidates mined above the previous sync height, but only one new payment.
        val after = summary(4, listOf(incoming(1, 1_001L), incoming(2, 1_002L)))
        assertEquals(IncomingNotice(1, null, "TAZ"), incomingNotice(summary(3), after, showAmount = true))
    }

    @Test
    fun `no amount when the new payment is not in the recent list`() {
        val after = summary(4, listOf(RecentTx(TxDirection.OUTGOING, Zatoshi(9), null), incoming(5, 900L)))
        assertEquals(IncomingNotice(1, null, "TAZ"), incomingNotice(summary(3), after, showAmount = true))
    }

    @Test
    fun `mainnet uses ZEC`() {
        val before = summary(0, network = WalletNetwork.MAINNET)
        val after = summary(1, network = WalletNetwork.MAINNET)
        assertEquals("ZEC", incomingNotice(before, after, showAmount = false)?.unit)
    }
}
