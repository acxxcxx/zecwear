package io.github.acxxcxx.zecwear.wear

import android.util.Log
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import io.github.acxxcxx.zecwear.shared.DataLayerPaths
import io.github.acxxcxx.zecwear.shared.WalletSummary
import io.github.acxxcxx.zecwear.wear.complication.requestComplicationUpdate
import io.github.acxxcxx.zecwear.wear.notification.IncomingNotifier
import io.github.acxxcxx.zecwear.wear.notification.incomingNotice
import io.github.acxxcxx.zecwear.wear.tile.requestTileUpdate

/**
 * Receives the summary and the settings items from the phone, also while the watch app is
 * closed, keeps them, and asks the Tile to redraw. A new summary also refreshes the complication
 * and, when the phone counted a new incoming payment, shows a notification.
 *
 * The manifest filter limits deliveries to [DataLayerPaths.SUMMARY] and [DataLayerPaths.SETTINGS];
 * the path is checked again here.
 */
class SummaryListenerService : WearableListenerService() {
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        var changed = false
        var summaryChanged = false
        dataEvents
            .filter { it.type == DataEvent.TYPE_CHANGED }
            .forEach { event ->
                val bytes = event.dataItem.data ?: return@forEach
                // Only the outcome is logged, never the content.
                when (event.dataItem.uri.path) {
                    DataLayerPaths.SUMMARY -> {
                        val store = SummaryStore.get(this)
                        val previous = store.summary.value
                        if (store.save(bytes)) {
                            changed = true
                            summaryChanged = true
                            notifyIncoming(previous)
                        } else {
                            Log.w(TAG, "ignored a summary that does not decode")
                        }
                    }

                    DataLayerPaths.SETTINGS -> {
                        if (WatchSettingsStore.get(this).save(bytes)) {
                            changed = true
                        } else {
                            Log.w(TAG, "ignored settings that do not decode")
                        }
                    }
                }
            }
        if (changed) requestTileUpdate(this)
        if (summaryChanged) requestComplicationUpdate(this)
    }

    private fun notifyIncoming(previous: WalletSummary?) {
        val current = SummaryStore.get(this).summary.value ?: return
        val showAmount =
            WatchSettingsStore
                .get(this)
                .settings.value.showAmountInNotification
        incomingNotice(previous, current, showAmount)?.let { IncomingNotifier.show(this, it) }
    }

    private companion object {
        const val TAG = "SummaryListener"
    }
}
