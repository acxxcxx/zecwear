package io.github.acxxcxx.zecwear.wear.complication

import io.github.acxxcxx.zecwear.shared.WalletNetwork
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.shared.Zatoshi
import io.github.acxxcxx.zecwear.wear.STALE_AFTER_SEC
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ComplicationStateTest {
    private val updated = 1_800_000_000L

    private fun summary(network: WalletNetwork = WalletNetwork.TESTNET) =
        WalletSummary(
            network = network,
            spendable = Zatoshi(123_456_789),
            pending = Zatoshi(0),
            syncHeight = 100,
            networkHeight = 100,
            updatedAtEpochSec = updated,
            recent = emptyList(),
        )

    @Test
    fun `no summary means no data`() {
        assertEquals(ComplicationState.NoData, complicationState(null, updated))
    }

    @Test
    fun `every state has a label, so the complication is never empty`() {
        assertEquals(NO_DATA_LABEL, ComplicationState.NoData.label())
        assertEquals("TAZ", complicationState(summary(), updated).label())
        assertEquals("ZEC", complicationState(summary(WalletNetwork.MAINNET), updated + STALE_AFTER_SEC).label())
    }

    @Test
    fun `just synced fills the ring`() {
        assertEquals(
            ComplicationState.Fresh("TAZ", FRESHNESS_RANGE_SEC),
            complicationState(summary(), updated),
        )
    }

    @Test
    fun `ring empties towards the out-of-date limit`() {
        val state = complicationState(summary(), updated + STALE_AFTER_SEC - 1)
        assertEquals(ComplicationState.Fresh("TAZ", 1L), state)
    }

    @Test
    fun `out of date at the limit, same rule as the Tile`() {
        assertEquals(ComplicationState.Stale("TAZ"), complicationState(summary(), updated + STALE_AFTER_SEC))
    }

    @Test
    fun `watch clock behind the phone counts as fresh with a full ring`() {
        assertEquals(
            ComplicationState.Fresh("TAZ", FRESHNESS_RANGE_SEC),
            complicationState(summary(), updated - 600),
        )
    }

    @Test
    fun `mainnet uses ZEC`() {
        assertEquals(ComplicationState.Stale("ZEC"), complicationState(summary(WalletNetwork.MAINNET), Long.MAX_VALUE))
    }

    @Test
    fun `no state carries an amount`() {
        // Privacy invariant: the complication is on the watch face, so its data has no amount
        // field at all. Field names are checked so that adding one fails this test.
        val forbidden = listOf("spendable", "pending", "total", "balance", "amount", "zatoshi")
        listOf(ComplicationState.Fresh::class.java, ComplicationState.Stale::class.java).forEach { type ->
            type.declaredFields.forEach { field ->
                assertFalse(field.name, forbidden.any { field.name.contains(it, ignoreCase = true) })
            }
        }
    }
}
