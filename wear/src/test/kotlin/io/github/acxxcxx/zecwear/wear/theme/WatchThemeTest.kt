package io.github.acxxcxx.zecwear.wear.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class WatchThemeTest {
    @Test
    fun `default theme is the yellow Amber theme`() {
        assertEquals(WatchTheme.AMBER, WatchTheme.DEFAULT)
    }

    @Test
    fun `the renamed Amber theme keeps the id stored by earlier versions`() {
        assertEquals(WatchTheme.AMBER, WatchTheme.fromId("zcash"))
    }

    @Test
    fun `stored ids map back to their theme`() {
        WatchTheme.entries.forEach { assertEquals(it, WatchTheme.fromId(it.id)) }
    }

    @Test
    fun `unknown or missing ids fall back to the default`() {
        assertEquals(WatchTheme.DEFAULT, WatchTheme.fromId(null))
        assertEquals(WatchTheme.DEFAULT, WatchTheme.fromId("removed-theme"))
    }

    @Test
    fun `cycling visits every theme and wraps around`() {
        val seen = generateSequence(WatchTheme.DEFAULT) { it.next() }.take(WatchTheme.entries.size).toSet()
        assertEquals(WatchTheme.entries.toSet(), seen)
        assertEquals(WatchTheme.DEFAULT, WatchTheme.entries.last().next())
    }

    @Test
    fun `ids are unique`() {
        assertEquals(
            WatchTheme.entries.size,
            WatchTheme.entries
                .map { it.id }
                .toSet()
                .size,
        )
    }
}
