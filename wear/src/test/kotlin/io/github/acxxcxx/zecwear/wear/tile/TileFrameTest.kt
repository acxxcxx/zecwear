package io.github.acxxcxx.zecwear.wear.tile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TileFrameTest {
    private val now = 1_800_000_000_000L

    @Test
    fun `nothing pending gives one hidden frame valid forever`() {
        assertEquals(
            listOf(TileFrame(0L, FOREVER_MILLIS, revealed = false, showRefreshResult = false, stale = false)),
            planFrames(now, null, null, null),
        )
    }

    @Test
    fun `revealed balance hides again at the reveal end`() {
        val frames = planFrames(now, now + 10_000, null, null)
        assertEquals(2, frames.size)
        assertTrue(frames[0].revealed)
        assertEquals(now + 10_000, frames[0].endMillis)
        assertFalse(frames[1].revealed)
        assertEquals(now + 10_000, frames[1].startMillis)
        assertEquals(FOREVER_MILLIS, frames[1].endMillis)
    }

    @Test
    fun `expired reveal never shows`() {
        val frames = planFrames(now, now - 1, null, null)
        assertEquals(1, frames.size)
        assertFalse(frames.single().revealed)
        assertFalse(planFrames(now, now, null, null).single().revealed)
    }

    @Test
    fun `summary already out of date is stale from the first frame`() {
        assertTrue(planFrames(now, null, null, now - 1).single().stale)
        assertTrue(planFrames(now, null, null, now).single().stale)
    }

    @Test
    fun `summary turns stale later in the timeline`() {
        val frames = planFrames(now, null, null, now + 60_000)
        assertFalse(frames[0].stale)
        assertTrue(frames[1].stale)
        assertEquals(now + 60_000, frames[1].startMillis)
    }

    @Test
    fun `all changes are split in time order without gaps`() {
        val frames = planFrames(now, now + 10_000, now + 3_000, now + 5_000)
        assertEquals(listOf(0L, now + 3_000, now + 5_000, now + 10_000), frames.map { it.startMillis })
        frames.zipWithNext { a, b -> assertEquals(a.endMillis, b.startMillis) }
        assertEquals(listOf(true, false, false, false), frames.map { it.showRefreshResult })
        assertEquals(listOf(false, false, true, true), frames.map { it.stale })
        assertEquals(listOf(true, true, true, false), frames.map { it.revealed })
    }

    @Test
    fun `equal change moments make one boundary`() {
        val frames = planFrames(now, now + 3_000, now + 3_000, null)
        assertEquals(2, frames.size)
        assertTrue(frames[0].revealed && frames[0].showRefreshResult)
        assertFalse(frames[1].revealed || frames[1].showRefreshResult)
    }
}
