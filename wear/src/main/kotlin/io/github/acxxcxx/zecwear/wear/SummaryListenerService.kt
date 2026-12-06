package io.github.acxxcxx.zecwear.wear

import android.util.Log
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import io.github.acxxcxx.zecwear.shared.DataLayerPaths

/**
 * Receives the summary item from the phone, also while the watch app is closed, and caches it.
 *
 * The manifest filter limits deliveries to [DataLayerPaths.SUMMARY]; the path is checked again here.
 */
class SummaryListenerService : WearableListenerService() {
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        val store = SummaryStore.get(this)
        dataEvents
            .filter { it.type == DataEvent.TYPE_CHANGED && it.dataItem.uri.path == DataLayerPaths.SUMMARY }
            .mapNotNull { it.dataItem.data }
            .forEach { bytes ->
                // Only the outcome is logged, never the content.
                if (!store.save(bytes)) Log.w(TAG, "ignored a summary that does not decode")
            }
    }

    private companion object {
        const val TAG = "SummaryListener"
    }
}
