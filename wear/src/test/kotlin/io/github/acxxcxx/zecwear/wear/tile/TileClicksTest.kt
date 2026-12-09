package io.github.acxxcxx.zecwear.wear.tile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TileClicksTest {
    private val serial = 1_800_000_000_123L

    @Test
    fun `click from the tile on screen is accepted once per action`() {
        for (action in TileAction.entries) {
            assertEquals(action, TileClicks.parse(TileClicks.id(action, serial), serial))
        }
    }

    @Test
    fun `click from an older tile is ignored`() {
        // A redraw after new data repeats the last clicked id; it must not reveal the balance again.
        assertNull(TileClicks.parse(TileClicks.id(TileAction.SHOW, serial), serial + 1))
        assertNull(TileClicks.parse(TileClicks.id(TileAction.SHOW, serial - 1), serial))
    }

    @Test
    fun `missing or foreign ids are ignored`() {
        assertNull(TileClicks.parse(null, serial))
        assertNull(TileClicks.parse("", serial))
        assertNull(TileClicks.parse("show", serial))
        assertNull(TileClicks.parse("show#", serial))
        assertNull(TileClicks.parse("show#abc", serial))
        assertNull(TileClicks.parse("send#$serial", serial))
    }
}
