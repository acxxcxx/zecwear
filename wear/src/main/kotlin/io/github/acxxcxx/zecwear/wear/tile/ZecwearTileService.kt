package io.github.acxxcxx.zecwear.wear.tile

import android.content.Context
import androidx.concurrent.futures.SuspendToFutureAdapter
import androidx.core.content.edit
import androidx.wear.protolayout.LayoutElementBuilders.Layout
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.ResourceBuilders.Resources
import androidx.wear.protolayout.TimelineBuilders.TimeInterval
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.TimelineBuilders.TimelineEntry
import androidx.wear.tiles.RequestBuilders.ResourcesRequest
import androidx.wear.tiles.RequestBuilders.TileRequest
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.wear.RefreshRequester
import io.github.acxxcxx.zecwear.wear.RefreshResult
import io.github.acxxcxx.zecwear.wear.STALE_AFTER_SEC
import io.github.acxxcxx.zecwear.wear.SummaryStore
import io.github.acxxcxx.zecwear.wear.WatchSettingsStore
import io.github.acxxcxx.zecwear.wear.theme.ThemeStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * The zecwear Tile: the cached summary, hidden until tapped, with the time of the last sync and
 * a refresh chip.
 *
 * A revealed balance hides again after the reveal time set on the phone ([WatchSettingsStore]).
 * While the Tile is on screen the watch clock hides it (a dynamic visibility in the layout);
 * a later frame of the Tile timeline keeps it hidden when the Tile is shown again. Neither needs
 * this service to be alive.
 * The reveal state itself lives only in memory: if the process dies, the next Tile is hidden.
 */
class ZecwearTileService : TileService() {
    override fun onTileRequest(requestParams: TileRequest): ListenableFuture<Tile> =
        SuspendToFutureAdapter.launchFuture(Dispatchers.Main) { buildTile(requestParams) }

    override fun onTileResourcesRequest(requestParams: ResourcesRequest): ListenableFuture<Resources> =
        SuspendToFutureAdapter.launchFuture(Dispatchers.Main) {
            Resources.Builder().setVersion(RESOURCES_VERSION).build()
        }

    private suspend fun buildTile(request: TileRequest): Tile {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val shownSerial = prefs.getLong(KEY_SERIAL, 0L)
        val summary = SummaryStore.get(this).summary.value
        handleClick(TileClicks.parse(request.currentState?.lastClickableId, shownSerial), summary)

        val serial = maxOf(System.currentTimeMillis(), shownSerial + 1)
        prefs.edit { putLong(KEY_SERIAL, serial) }
        val now = System.currentTimeMillis()
        val frames =
            planFrames(
                nowMillis = now,
                revealUntilMillis = revealUntilMillis,
                refreshUntilMillis = refreshUntilMillis,
                staleAtMillis = summary?.let { (it.updatedAtEpochSec + STALE_AFTER_SEC) * MILLIS_PER_SEC },
            )
        val colors =
            ThemeStore
                .get(this)
                .theme.value.palette
                .tileColors(this)
        val timeline = Timeline.Builder()
        for (frame in frames) {
            val root =
                tileLayout(
                    this,
                    request.deviceConfiguration,
                    colors,
                    TileContent(summary, frame, refreshResult, serial, now, revealUntilMillis),
                )
            timeline.addTimelineEntry(frame.entry(root))
        }
        return Tile
            .Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setTileTimeline(timeline.build())
            // Redrawn when data or settings arrive (requestTileUpdate); the timeline covers the rest.
            .setFreshnessIntervalMillis(0L)
            .build()
    }

    private suspend fun handleClick(
        action: TileAction?,
        summary: WalletSummary?,
    ) {
        when (action) {
            TileAction.SHOW -> {
                val seconds =
                    WatchSettingsStore
                        .get(this)
                        .settings.value.revealSeconds
                revealUntilMillis = summary?.let { System.currentTimeMillis() + seconds * MILLIS_PER_SEC }
            }

            TileAction.HIDE -> {
                revealUntilMillis = null
            }

            TileAction.REFRESH -> {
                refreshResult = requestRefresh()
                refreshUntilMillis = System.currentTimeMillis() + REFRESH_RESULT_MILLIS
            }

            null -> {}
        }
    }

    /**
     * The last frame carries no validity at all: the renderer shows such an entry whenever no
     * other entry is valid, and prefers a valid entry with a shorter window while one exists.
     * Every other frame has a real end. On the Wear OS 5 renderer, an end of `Long.MAX_VALUE`
     * left no valid entry (empty Tile), and an unset end inside a validity counted as already
     * over, which kept a revealed balance on screen.
     */
    private fun TileFrame.entry(root: LayoutElement): TimelineEntry {
        val entry = TimelineEntry.Builder().setLayout(Layout.Builder().setRoot(root).build())
        if (endMillis != FOREVER_MILLIS) {
            val validity = TimeInterval.Builder().setEndMillis(endMillis)
            if (startMillis > 0L) validity.setStartMillis(startMillis)
            entry.setValidity(validity.build())
        }
        return entry.build()
    }

    private suspend fun requestRefresh(): RefreshResult =
        withTimeoutOrNull(REFRESH_TIMEOUT_MILLIS) {
            suspendCancellableCoroutine { cont ->
                RefreshRequester.request(this@ZecwearTileService) { result ->
                    if (cont.isActive) cont.resume(result)
                }
            }
        } ?: RefreshResult.FAILED

    private companion object {
        const val RESOURCES_VERSION = "1"
        const val PREFS_NAME = "zecwear_tile"
        const val KEY_SERIAL = "serial"
        const val MILLIS_PER_SEC = 1_000L
        const val REFRESH_RESULT_MILLIS = 3_000L
        const val REFRESH_TIMEOUT_MILLIS = 5_000L

        @Volatile
        var revealUntilMillis: Long? = null

        @Volatile
        var refreshUntilMillis: Long? = null

        @Volatile
        var refreshResult: RefreshResult? = null
    }
}

/** Asks the system to redraw the zecwear Tile, for example after new data arrived. */
fun requestTileUpdate(context: Context) {
    TileService.getUpdater(context).requestUpdate(ZecwearTileService::class.java)
}
