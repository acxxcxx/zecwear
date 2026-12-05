package io.github.acxxcxx.zecwear.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ZatoshiTest {
    @Test
    fun formatsWholeAndFractionalAmounts() {
        val cases =
            listOf(
                0L to "0.0",
                1L to "0.00000001",
                100_000_000L to "1.0",
                150_000_000L to "1.5",
                123_456_789L to "1.23456789",
                Zatoshi.MAX_MONEY to "21000000.0",
            )
        for ((zat, expected) in cases) {
            assertEquals(expected, Zatoshi(zat).toZecString(), "zatoshi=$zat")
        }
    }

    @Test
    fun rejectsOutOfRangeValues() {
        assertFailsWith<IllegalArgumentException> { Zatoshi(-1) }
        assertFailsWith<IllegalArgumentException> { Zatoshi(Zatoshi.MAX_MONEY + 1) }
    }

    @Test
    fun additionStaysInRange() {
        assertEquals(Zatoshi(3), Zatoshi(1) + Zatoshi(2))
        assertFailsWith<IllegalArgumentException> { Zatoshi(Zatoshi.MAX_MONEY) + Zatoshi(1) }
    }
}
