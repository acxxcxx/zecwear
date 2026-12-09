package io.github.acxxcxx.zecwear.shared

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/**
 * Data Layer paths shared by the phone and the watch. The version in a path changes only when an
 * item's meaning changes; a new schema version that older data still decodes under keeps the path.
 */
object DataLayerPaths {
    /** `DataItem` holding the latest [WalletSummary], encoded with [SummaryCodec]. */
    const val SUMMARY: String = "/zecwear/v1/summary"

    /** Message from the watch asking the phone to sync now. Carries no payload. */
    const val REFRESH: String = "/zecwear/v1/refresh"

    /** `DataItem` holding the user's [WatchSettings], encoded with [SettingsCodec]. */
    const val SETTINGS: String = "/zecwear/v1/settings"
}

/** Outcome of [SummaryCodec.decode]. */
sealed interface DecodeResult {
    data class Ok(
        val summary: WalletSummary,
    ) : DecodeResult

    /** Written by a newer phone app; the watch app needs an update. */
    data class UnsupportedVersion(
        val version: Int,
    ) : DecodeResult

    /** Truncated, oversized, or out-of-range data. */
    data object Malformed : DecodeResult
}

/**
 * Fixed binary encoding of [WalletSummary] for the Data Layer.
 *
 * Layout of schema version 2 (big-endian):
 *
 * | Field | Type |
 * |---|---|
 * | schema version | byte |
 * | network | byte (0 testnet, 1 mainnet) |
 * | spendable, pending | long zatoshi each |
 * | syncHeight, networkHeight, updatedAtEpochSec | long each |
 * | incomingCount | long (-1 if unknown); absent in version 1 |
 * | recent count | byte, 0..[WalletSummary.MAX_RECENT] |
 * | per transaction | direction byte (0 in, 1 out), amount long, mined height long (-1 if unmined) |
 *
 * Version 1 is the same without incomingCount. The phone writes version 2; the watch still reads
 * version 1, which its cache holds after an update.
 *
 * Every field is a number, so the payload size depends only on the number of transactions
 * ([sizeFor]). There is no room for an address, memo, transaction id or key, and a test keeps
 * it that way.
 */
object SummaryCodec {
    private const val V1_HEADER_BYTES = 2 + 5 * Long.SIZE_BYTES + 1
    private const val TX_BYTES = 1 + 2 * Long.SIZE_BYTES
    private const val UNMINED = -1L
    private const val UNKNOWN_COUNT = -1L
    private const val V1 = 1

    /** Exact payload size for a summary with [recentCount] transactions, in schema [version]. */
    fun sizeFor(
        recentCount: Int,
        version: Int = WalletSummary.SCHEMA_VERSION,
    ): Int = V1_HEADER_BYTES + (if (version > V1) Long.SIZE_BYTES else 0) + recentCount * TX_BYTES

    fun encode(summary: WalletSummary): ByteArray {
        val bytes = ByteArrayOutputStream(sizeFor(summary.recent.size))
        DataOutputStream(bytes).use { out ->
            out.writeByte(WalletSummary.SCHEMA_VERSION)
            out.writeByte(summary.network.ordinal)
            out.writeLong(summary.spendable.value)
            out.writeLong(summary.pending.value)
            out.writeLong(summary.syncHeight)
            out.writeLong(summary.networkHeight)
            out.writeLong(summary.updatedAtEpochSec)
            out.writeLong(summary.incomingCount ?: UNKNOWN_COUNT)
            out.writeByte(summary.recent.size)
            for (tx in summary.recent) {
                out.writeByte(tx.direction.ordinal)
                out.writeLong(tx.amount.value)
                out.writeLong(tx.minedHeight ?: UNMINED)
            }
        }
        return bytes.toByteArray()
    }

    fun decode(bytes: ByteArray): DecodeResult {
        if (bytes.isEmpty()) return DecodeResult.Malformed
        val version = bytes[0].toInt()
        return when (version) {
            V1, WalletSummary.SCHEMA_VERSION -> decodeVersion(bytes, version)
            else -> DecodeResult.UnsupportedVersion(version)
        }
    }

    @Suppress("SwallowedException") // The cause is the malformed payload itself; nothing more to report.
    private fun decodeVersion(
        bytes: ByteArray,
        version: Int,
    ): DecodeResult =
        try {
            DataInputStream(ByteArrayInputStream(bytes, 1, bytes.size - 1)).use { input ->
                val network = WalletNetwork.entries.at(input.readUnsignedByte())
                val spendable = Zatoshi(input.readLong())
                val pending = Zatoshi(input.readLong())
                require(spendable.value + pending.value <= Zatoshi.MAX_MONEY) { "total above maximum supply" }
                val syncHeight = height(input.readLong())
                val networkHeight = height(input.readLong())
                val updatedAt = input.readLong()
                val incomingCount = if (version > V1) incomingCount(input.readLong()) else null
                val count = input.readUnsignedByte()
                require(bytes.size == sizeFor(count, version)) { "payload size does not match $count transactions" }
                val recent =
                    List(count) {
                        RecentTx(
                            direction = TxDirection.entries.at(input.readUnsignedByte()),
                            amount = Zatoshi(input.readLong()),
                            minedHeight = input.readLong().takeIf { it != UNMINED }?.let(::height),
                        )
                    }
                DecodeResult.Ok(
                    WalletSummary(
                        network,
                        spendable,
                        pending,
                        syncHeight,
                        networkHeight,
                        updatedAt,
                        recent,
                        incomingCount,
                    ),
                )
            }
        } catch (e: IOException) {
            DecodeResult.Malformed
        } catch (e: IllegalArgumentException) {
            DecodeResult.Malformed
        }

    private fun <T> List<T>.at(index: Int): T = requireNotNull(getOrNull(index)) { "unknown value $index" }

    private fun incomingCount(value: Long): Long? {
        require(value >= UNKNOWN_COUNT) { "negative incoming count" }
        return value.takeIf { it != UNKNOWN_COUNT }
    }

    private fun height(value: Long): Long {
        require(value >= 0) { "negative block height" }
        return value
    }
}
