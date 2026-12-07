package io.github.acxxcxx.zecwear.shared

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsCodecTest {
    @Test
    fun defaultRevealIsTenSeconds() = assertEquals(10, WatchSettings().revealSeconds)

    @Test
    fun roundTripsEveryChoiceAndTheBounds() {
        val values = WatchSettings.REVEAL_CHOICES + WatchSettings.MIN_REVEAL_SECONDS + WatchSettings.MAX_REVEAL_SECONDS
        for (seconds in values) {
            val settings = WatchSettings(seconds)
            assertEquals(settings, SettingsCodec.decode(SettingsCodec.encode(settings)))
        }
    }

    @Test
    fun choicesAreWithinBounds() {
        WatchSettings.REVEAL_CHOICES.forEach { WatchSettings(it) }
        assertTrue(WatchSettings.DEFAULT_REVEAL_SECONDS in WatchSettings.REVEAL_CHOICES)
    }

    @Test
    fun payloadIsAlwaysThreeBytes() {
        assertContentEquals(byteArrayOf(2, 10, 0), SettingsCodec.encode(WatchSettings()))
        assertEquals(SettingsCodec.SIZE, SettingsCodec.encode(WatchSettings(WatchSettings.MAX_REVEAL_SECONDS)).size)
    }

    @Test
    fun amountInNotificationIsOffByDefaultAndRoundTrips() {
        assertFalse(WatchSettings().showAmountInNotification)
        val on = WatchSettings(30, showAmountInNotification = true)
        assertContentEquals(byteArrayOf(2, 30, 1), SettingsCodec.encode(on))
        assertEquals(on, SettingsCodec.decode(SettingsCodec.encode(on)))
    }

    @Test
    fun readsVersionOneWithEveryFlagOff() {
        assertEquals(WatchSettings(30), SettingsCodec.decode(byteArrayOf(1, 30)))
    }

    @Test
    fun rejectsUnknownFlags() {
        assertNull(SettingsCodec.decode(byteArrayOf(2, 10, 2)))
        assertNull(SettingsCodec.decode(byteArrayOf(2, 10, -1)))
    }

    @Test
    fun rejectsOutOfRangeValues() {
        assertFailsWith<IllegalArgumentException> { WatchSettings(0) }
        assertFailsWith<IllegalArgumentException> { WatchSettings(WatchSettings.MAX_REVEAL_SECONDS + 1) }
        assertNull(SettingsCodec.decode(byteArrayOf(1, 0)))
        assertNull(SettingsCodec.decode(byteArrayOf(1, 2)))
        assertNull(SettingsCodec.decode(byteArrayOf(1, 121)))
        assertNull(SettingsCodec.decode(byteArrayOf(1, -1)))
        assertNull(SettingsCodec.decode(byteArrayOf(2, 2, 0)))
        assertNull(SettingsCodec.decode(byteArrayOf(2, 121, 1)))
    }

    @Test
    fun rejectsWrongSizeOrVersion() {
        assertNull(SettingsCodec.decode(ByteArray(0)))
        assertNull(SettingsCodec.decode(byteArrayOf(1)))
        assertNull(SettingsCodec.decode(byteArrayOf(1, 10, 0)))
        assertNull(SettingsCodec.decode(byteArrayOf(2, 10)))
        assertNull(SettingsCodec.decode(byteArrayOf(2, 10, 0, 0)))
        assertNull(SettingsCodec.decode(byteArrayOf(3, 10, 0)))
    }
}
