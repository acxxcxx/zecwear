package io.github.acxxcxx.zecwear.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SummaryCodecTest {
    private val fullRecent =
        listOf(
            RecentTx(TxDirection.INCOMING, Zatoshi(995_000), minedHeight = 4_699_574),
            RecentTx(TxDirection.OUTGOING, Zatoshi(1), minedHeight = 0),
            RecentTx(TxDirection.INCOMING, Zatoshi(Zatoshi.MAX_MONEY), minedHeight = null),
            RecentTx(TxDirection.OUTGOING, Zatoshi.ZERO, minedHeight = Long.MAX_VALUE),
            RecentTx(TxDirection.INCOMING, Zatoshi(225_000), minedHeight = 4_700_000),
        )

    private fun summary(
        recent: List<RecentTx> = fullRecent,
        spendable: Zatoshi = Zatoshi(1_320_000),
        pending: Zatoshi = Zatoshi.ZERO,
    ) = WalletSummary(
        network = WalletNetwork.TESTNET,
        spendable = spendable,
        pending = pending,
        syncHeight = 4_699_941,
        networkHeight = 4_699_941,
        updatedAtEpochSec = 1_796_491_843,
        recent = recent,
        incomingCount = 3,
    )

    private fun roundTrip(original: WalletSummary) {
        val decoded = SummaryCodec.decode(SummaryCodec.encode(original))
        assertEquals(DecodeResult.Ok(original), decoded)
    }

    @Test
    fun roundTripsFullSummary() = roundTrip(summary())

    @Test
    fun roundTripsEmptyAndMainnet() = roundTrip(summary(recent = emptyList()).copy(network = WalletNetwork.MAINNET))

    @Test
    fun roundTripsZatoshiBounds() {
        roundTrip(summary(spendable = Zatoshi.ZERO, pending = Zatoshi.ZERO))
        roundTrip(summary(spendable = Zatoshi(Zatoshi.MAX_MONEY), pending = Zatoshi.ZERO))
        roundTrip(summary(spendable = Zatoshi(Zatoshi.MAX_MONEY - 1), pending = Zatoshi(1)))
    }

    @Test
    fun payloadSizeDependsOnlyOnTransactionCount() {
        // Every field is a fixed-size number. If a text field such as an address or memo were
        // added, the size would no longer match and this test would fail.
        for (count in 0..WalletSummary.MAX_RECENT) {
            val encoded = SummaryCodec.encode(summary(recent = fullRecent.take(count)))
            assertEquals(SummaryCodec.sizeFor(count), encoded.size, "size for $count transactions")
        }
        assertEquals(51, SummaryCodec.sizeFor(0))
        assertEquals(43, SummaryCodec.sizeFor(0, version = 1))
        assertEquals(17, SummaryCodec.sizeFor(1) - SummaryCodec.sizeFor(0))
    }

    @Test
    fun readsVersionOneWithoutIncomingCount() {
        // Version 1 is version 2 without the incoming count after updatedAtEpochSec.
        val v2 = SummaryCodec.encode(summary())
        val countAt = 2 + 5 * Long.SIZE_BYTES
        val v1 = v2.copyOfRange(0, countAt) + v2.copyOfRange(countAt + Long.SIZE_BYTES, v2.size)
        v1[0] = 1
        assertEquals(DecodeResult.Ok(summary().copy(incomingCount = null)), SummaryCodec.decode(v1))
    }

    @Test
    fun roundTripsUnknownIncomingCount() = roundTrip(summary().copy(incomingCount = null))

    @Test
    fun rejectsNegativeIncomingCount() {
        val bytes = SummaryCodec.encode(summary())
        val countAt = 2 + 5 * Long.SIZE_BYTES
        bytes[countAt] = -1 // sign bit set, below the -1 "unknown" marker
        bytes[countAt + Long.SIZE_BYTES - 1] = 0
        assertIs<DecodeResult.Malformed>(SummaryCodec.decode(bytes))
    }

    @Test
    fun startsWithSchemaVersion() {
        assertEquals(WalletSummary.SCHEMA_VERSION, SummaryCodec.encode(summary())[0].toInt())
    }

    @Test
    fun reportsNewerSchema() {
        val bytes = SummaryCodec.encode(summary()).also { it[0] = 3 }
        assertEquals(DecodeResult.UnsupportedVersion(3), SummaryCodec.decode(bytes))
    }

    @Test
    fun rejectsTruncatedAndOversizedPayloads() {
        val bytes = SummaryCodec.encode(summary())
        assertIs<DecodeResult.Malformed>(SummaryCodec.decode(ByteArray(0)))
        for (length in 1 until bytes.size) {
            assertIs<DecodeResult.Malformed>(SummaryCodec.decode(bytes.copyOf(length)), "length $length")
        }
        assertIs<DecodeResult.Malformed>(SummaryCodec.decode(bytes + 0))
    }

    @Test
    fun rejectsOutOfRangeValues() {
        val base = SummaryCodec.encode(summary(recent = emptyList()))

        fun withLongAt(
            offset: Int,
            value: Long,
        ) = base.copyOf().also { bytes ->
            for (i in 0 until Long.SIZE_BYTES) {
                bytes[offset + i] = (value ushr (8 * (Long.SIZE_BYTES - 1 - i))).toByte()
            }
        }
        val spendableOffset = 2
        val pendingOffset = spendableOffset + Long.SIZE_BYTES
        val syncHeightOffset = pendingOffset + Long.SIZE_BYTES

        assertIs<DecodeResult.Malformed>(SummaryCodec.decode(withLongAt(spendableOffset, -1)))
        assertIs<DecodeResult.Malformed>(SummaryCodec.decode(withLongAt(spendableOffset, Zatoshi.MAX_MONEY + 1)))
        // Each amount is in range, but spendable + pending exceeds the maximum supply.
        assertIs<DecodeResult.Malformed>(SummaryCodec.decode(withLongAt(pendingOffset, Zatoshi.MAX_MONEY)))
        assertIs<DecodeResult.Malformed>(SummaryCodec.decode(withLongAt(syncHeightOffset, -5)))
        assertIs<DecodeResult.Malformed>(SummaryCodec.decode(base.copyOf().also { it[1] = 7 }))
        assertIs<DecodeResult.Malformed>(SummaryCodec.decode(base.copyOf().also { it[base.size - 1] = 6 }))
    }

    @Test
    fun pathsAreVersioned() {
        assertEquals("/zecwear/v1/summary", DataLayerPaths.SUMMARY)
        assertEquals("/zecwear/v1/refresh", DataLayerPaths.REFRESH)
    }
}
