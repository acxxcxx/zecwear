package io.github.acxxcxx.zecwear.shared

/**
 * An amount of ZEC in zatoshi, the smallest unit (1 ZEC = 100,000,000 zatoshi).
 *
 * Amounts are always integers so that balances shown on the watch match the
 * wallet exactly; decimal formatting happens only in [toZecString].
 */
@JvmInline
value class Zatoshi(
    val value: Long,
) : Comparable<Zatoshi> {
    init {
        require(value in 0..MAX_MONEY) { "zatoshi out of range: $value" }
    }

    override fun compareTo(other: Zatoshi): Int = value.compareTo(other.value)

    operator fun plus(other: Zatoshi): Zatoshi = Zatoshi(Math.addExact(value, other.value))

    /** Formats as a ZEC decimal string, trimming trailing zeros but keeping at least one decimal. */
    fun toZecString(): String {
        val whole = value / ZATOSHI_PER_ZEC
        val fraction =
            (value % ZATOSHI_PER_ZEC)
                .toString()
                .padStart(DECIMALS, '0')
                .trimEnd('0')
                .ifEmpty { "0" }
        return "$whole.$fraction"
    }

    companion object {
        const val ZATOSHI_PER_ZEC: Long = 100_000_000L
        const val DECIMALS: Int = 8

        /** Maximum supply, 21,000,000 ZEC; no valid balance can exceed it. */
        const val MAX_MONEY: Long = 21_000_000L * ZATOSHI_PER_ZEC

        val ZERO = Zatoshi(0)
    }
}
