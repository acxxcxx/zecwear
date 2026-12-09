package io.github.acxxcxx.zecwear.wear.complication

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import io.github.acxxcxx.zecwear.wear.R
import io.github.acxxcxx.zecwear.wear.SummaryStore
import io.github.acxxcxx.zecwear.wear.WearActivity

/**
 * The zecwear complication: a ring that shows how fresh the phone's data is, never an amount (see
 * [ComplicationState]).
 *
 * The ring is full right after a sync and empty at the out-of-date limit. Only the network unit
 * is written inside it: an age such as "33M" was easy to misread as an amount. The system asks
 * again every few minutes (manifest update period) and whenever a new summary arrives
 * ([requestComplicationUpdate]). A tap opens the watch app.
 */
class ZecwearComplicationService : SuspendingComplicationDataSourceService() {
    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val summary = SummaryStore.get(this).summary.value
        val state = complicationState(summary, System.currentTimeMillis() / MILLIS_PER_SEC)
        return build(request.complicationType, state, openApp())
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? =
        build(type, ComplicationState.Fresh("ZEC", PREVIEW_SECONDS_LEFT), null)

    private fun build(
        type: ComplicationType,
        state: ComplicationState,
        tap: PendingIntent?,
    ): ComplicationData? {
        if (type != ComplicationType.RANGED_VALUE) return null
        val secondsLeft = (state as? ComplicationState.Fresh)?.secondsLeft ?: 0L
        val unit =
            when (state) {
                ComplicationState.NoData -> null
                is ComplicationState.Stale -> state.unit
                is ComplicationState.Fresh -> state.unit
            }
        return RangedValueComplicationData
            .Builder(secondsLeft.toFloat(), 0f, FRESHNESS_RANGE_SEC.toFloat(), plain(getString(descriptionOf(state))))
            .setText(unit?.let { plain(it) })
            .setTapAction(tap)
            .build()
    }

    private fun descriptionOf(state: ComplicationState): Int =
        when (state) {
            ComplicationState.NoData -> R.string.complication_description_no_data
            is ComplicationState.Stale -> R.string.complication_description_stale
            is ComplicationState.Fresh -> R.string.complication_description_fresh
        }

    private fun openApp(): PendingIntent =
        PendingIntent.getActivity(
            this,
            0,
            Intent(this, WearActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun plain(value: String): ComplicationText = PlainComplicationText.Builder(value).build()

    private companion object {
        const val MILLIS_PER_SEC = 1_000L

        // The picker preview: a ring three quarters full, as about half an hour after a sync.
        const val PREVIEW_SECONDS_LEFT = FRESHNESS_RANGE_SEC - 30L * 60L
    }
}

/** Asks every watch face that shows the zecwear complication to fetch it again. */
fun requestComplicationUpdate(context: Context) {
    ComplicationDataSourceUpdateRequester
        .create(context, ComponentName(context, ZecwearComplicationService::class.java))
        .requestUpdateAll()
}
