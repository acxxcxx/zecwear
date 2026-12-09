package io.github.acxxcxx.zecwear.wear.tile

/**
 * A stretch of time during which the Tile looks the same.
 *
 * The Tile is sent as a timeline of such frames, so the watch itself hides a revealed balance,
 * drops the refresh result and marks the data out of date at the right moment, without waking
 * this app or polling.
 */
data class TileFrame(
    val startMillis: Long,
    val endMillis: Long,
    val revealed: Boolean,
    val showRefreshResult: Boolean,
    val stale: Boolean,
)

/**
 * End of the last frame: it stays valid until the next Tile replaces the timeline. Only a marker
 * here; the Tile leaves such an end unset rather than sending this value to the renderer.
 */
const val FOREVER_MILLIS: Long = Long.MAX_VALUE

/**
 * Splits the time from [nowMillis] on into frames at each moment the Tile must change: when a
 * revealed balance hides again ([revealUntilMillis]), when the refresh result goes away
 * ([refreshUntilMillis]), and when the summary turns out of date ([staleAtMillis]).
 *
 * The first frame starts at 0 so that a watch clock slightly behind still finds a frame; the last
 * frame never ends. Moments already past are ignored, which also means a reveal that has expired
 * never shows.
 */
fun planFrames(
    nowMillis: Long,
    revealUntilMillis: Long?,
    refreshUntilMillis: Long?,
    staleAtMillis: Long?,
): List<TileFrame> {
    val changes =
        listOfNotNull(revealUntilMillis, refreshUntilMillis, staleAtMillis)
            .filter { it > nowMillis }
            .distinct()
            .sorted()
    val starts = listOf(nowMillis) + changes
    return starts.mapIndexed { index, start ->
        TileFrame(
            startMillis = if (index == 0) 0L else start,
            endMillis = starts.getOrNull(index + 1) ?: FOREVER_MILLIS,
            revealed = revealUntilMillis != null && start < revealUntilMillis,
            showRefreshResult = refreshUntilMillis != null && start < refreshUntilMillis,
            stale = staleAtMillis != null && start >= staleAtMillis,
        )
    }
}
