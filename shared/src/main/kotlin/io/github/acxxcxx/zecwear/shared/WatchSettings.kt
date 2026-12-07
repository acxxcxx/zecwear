package io.github.acxxcxx.zecwear.shared

/**
 * Display preferences the user picks on the phone and the watch applies.
 *
 * Holds no wallet data. [revealSeconds] is how long a balance the user tapped to show stays
 * visible before the watch hides it again; a short default keeps the balance private if the
 * user forgets to hide it. [showAmountInNotification] lets the "incoming payment" notification
 * show the amount; it is off by default because a notification can appear on a watch face that
 * others see.
 */
data class WatchSettings(
    val revealSeconds: Int = DEFAULT_REVEAL_SECONDS,
    val showAmountInNotification: Boolean = false,
) {
    init {
        require(revealSeconds in MIN_REVEAL_SECONDS..MAX_REVEAL_SECONDS) {
            "reveal time must be $MIN_REVEAL_SECONDS..$MAX_REVEAL_SECONDS seconds"
        }
    }

    companion object {
        const val SCHEMA_VERSION: Int = 2
        const val DEFAULT_REVEAL_SECONDS: Int = 10
        const val MIN_REVEAL_SECONDS: Int = 3
        const val MAX_REVEAL_SECONDS: Int = 120

        /** The choices the phone offers. */
        val REVEAL_CHOICES: List<Int> = listOf(5, DEFAULT_REVEAL_SECONDS, 30, 60)
    }
}

/**
 * Binary encoding of [WatchSettings] for the Data Layer item at [DataLayerPaths.SETTINGS].
 *
 * Layout of schema version 2: schema version byte, reveal seconds as an unsigned byte, then a
 * flags byte (bit 0: show the amount in notifications; other bits must be 0). Always [SIZE]
 * bytes, so the item cannot carry anything else. Version 1 had no flags byte and still decodes,
 * with every flag off.
 */
object SettingsCodec {
    const val SIZE: Int = 3
    private const val V1_SIZE = 2
    private const val V1 = 1
    private const val BYTE_MASK = 0xFF
    private const val FLAG_SHOW_AMOUNT = 0x01

    fun encode(settings: WatchSettings): ByteArray =
        byteArrayOf(
            WatchSettings.SCHEMA_VERSION.toByte(),
            settings.revealSeconds.toByte(),
            (if (settings.showAmountInNotification) FLAG_SHOW_AMOUNT else 0).toByte(),
        )

    /** The settings in [bytes], or null if they are malformed or from an unknown schema version. */
    fun decode(bytes: ByteArray): WatchSettings? {
        val version = bytes.firstOrNull()?.toInt()
        val flags =
            when {
                version == V1 && bytes.size == V1_SIZE -> 0
                version == WatchSettings.SCHEMA_VERSION && bytes.size == SIZE -> bytes[2].toInt() and BYTE_MASK
                else -> return null
            }
        val seconds = bytes[1].toInt() and BYTE_MASK
        val inRange = seconds in WatchSettings.MIN_REVEAL_SECONDS..WatchSettings.MAX_REVEAL_SECONDS
        val knownFlags = (flags and FLAG_SHOW_AMOUNT.inv()) == 0
        return if (inRange && knownFlags) {
            WatchSettings(seconds, showAmountInNotification = flags == FLAG_SHOW_AMOUNT)
        } else {
            null
        }
    }
}
