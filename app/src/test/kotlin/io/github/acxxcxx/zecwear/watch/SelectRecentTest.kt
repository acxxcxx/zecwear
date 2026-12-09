package io.github.acxxcxx.zecwear.watch

import io.github.acxxcxx.zecwear.shared.RecentTx
import io.github.acxxcxx.zecwear.shared.TxDirection
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.shared.Zatoshi
import org.junit.Test
import kotlin.test.assertEquals

class SelectRecentTest {
    private fun row(
        height: Long?,
        amount: Long = 1L,
        direction: TxDirection = TxDirection.INCOMING,
        expired: Boolean = false,
    ) = TxRow(direction, Zatoshi(amount), height, expired)

    @Test
    fun `unmined transactions come first, then the newest mined`() {
        val picked = selectRecent(listOf(row(100), row(null, amount = 7), row(300), row(200)))
        assertEquals(listOf(null, 300L, 200L, 100L), picked.map { it.minedHeight })
        assertEquals(Zatoshi(7), picked.first().amount)
    }

    @Test
    fun `keeps at most the summary limit`() {
        val picked = selectRecent((1L..20L).map { row(it) })
        assertEquals(WalletSummary.MAX_RECENT, picked.size)
        assertEquals(20L, picked.first().minedHeight)
    }

    @Test
    fun `expired transactions are left out`() {
        val picked = selectRecent(listOf(row(null, expired = true), row(5)))
        assertEquals(listOf(RecentTx(TxDirection.INCOMING, Zatoshi(1), 5L)), picked)
    }

    @Test
    fun `direction and amount are kept`() {
        val picked = selectRecent(listOf(row(9, amount = 42, direction = TxDirection.OUTGOING)))
        assertEquals(listOf(RecentTx(TxDirection.OUTGOING, Zatoshi(42), 9L)), picked)
    }

    @Test
    fun `no transactions gives an empty list`() {
        assertEquals(emptyList(), selectRecent(emptyList()))
    }

    @Test
    fun `incoming count leaves out outgoing and expired transactions`() {
        val rows =
            listOf(
                row(100),
                row(null),
                row(200, direction = TxDirection.OUTGOING),
                row(null, expired = true),
                row(300),
            )
        assertEquals(3L, countIncoming(rows))
        assertEquals(0L, countIncoming(emptyList()))
    }

    @Test
    fun `incoming count is not capped like the recent list`() {
        assertEquals(20L, countIncoming((1L..20L).map { row(it) }))
    }
}
