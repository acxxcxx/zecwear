package io.github.acxxcxx.zecwear.shared

/**
 * Display preferences the user picks on the phone and the watch applies.
 *
 * Holds no wallet data. [revealSeconds] is how long a balance the user tapped to show stays
 * visible before the watch hides it again; a short default keeps the balance private if the
 * user forgets to hide it.
 */
data class WatchSettings(
    val revealSeconds: Int = DEFAULT_REVEAL_SECONDS,
) {
    init {
        require(revealSeconds in MIN_REVEAL_SECONDS..MAX_REVEAL_SECONDS) {
            "reveal time must be $MIN_REVEAL_SECONDS..$MAX_REVEAL_SECONDS seconds"
        }
    }

    companion object {
        const val SCHEMA_VERSION: Int = 1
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
 * Layout of schema version 1: schema version byte, then reveal seconds as an unsigned byte.
 * Always [SIZE] bytes, so the item cannot carry anything else.
 */
object SettingsCodec {
    const val SIZE: Int = 2
    private const val BYTE_MASK = 0xFF

    fun encode(settings: WatchSettings): ByteArray =
        byteArrayOf(WatchSettings.SCHEMA_VERSION.toByte(), settings.revealSeconds.toByte())

    /** The settings in [bytes], or null if they are malformed or from an unknown schema version. */
    fun decode(bytes: ByteArray): WatchSettings? {
        val wellFormed = bytes.size == SIZE && bytes[0].toInt() == WatchSettings.SCHEMA_VERSION
        val seconds = if (wellFormed) bytes[1].toInt() and BYTE_MASK else return null
        val inRange = seconds in WatchSettings.MIN_REVEAL_SECONDS..WatchSettings.MAX_REVEAL_SECONDS
        return if (inRange) WatchSettings(seconds) else null
    }
}
