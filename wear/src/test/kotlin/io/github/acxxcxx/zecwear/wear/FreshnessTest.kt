package io.github.acxxcxx.zecwear.wear

import org.junit.Assert.assertEquals
import org.junit.Test

class FreshnessTest {
    private val taken = 1_800_000_000L

    private fun at(secondsLater: Long) = ageOf(taken, taken + secondsLater)

    @Test
    fun `under a minute is just now`() {
        assertEquals(Age(AgeUnit.JUST_NOW, 0, false), at(0))
        assertEquals(Age(AgeUnit.JUST_NOW, 0, false), at(59))
    }

    @Test
    fun `minutes, hours and days round down`() {
        assertEquals(Age(AgeUnit.MINUTES, 1, false), at(60))
        assertEquals(Age(AgeUnit.MINUTES, 59, false), at(3_599))
        assertEquals(Age(AgeUnit.HOURS, 1, false), at(3_600))
        assertEquals(Age(AgeUnit.HOURS, 23, true), at(86_399))
        assertEquals(Age(AgeUnit.DAYS, 3, true), at(3 * 86_400 + 5))
    }

    @Test
    fun `stale from two hours on`() {
        assertEquals(false, at(STALE_AFTER_SEC - 1).stale)
        assertEquals(true, at(STALE_AFTER_SEC).stale)
    }

    @Test
    fun `a summary from the future counts as fresh`() {
        assertEquals(Age(AgeUnit.JUST_NOW, 0, false), ageOf(taken, taken - 600))
    }
}
