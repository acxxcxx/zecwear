package io.github.acxxcxx.zecwear.watch

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import io.github.acxxcxx.zecwear.shared.DataLayerPaths
import io.github.acxxcxx.zecwear.sync.SyncWorker

/**
 * Turns a refresh request from the watch into one background sync.
 *
 * Play services delivers messages only from paired nodes running an app with this app's id and
 * signing key. The message body is ignored, and repeated requests collapse into the single
 * pending sync that [SyncWorker.syncNow] keeps, so a chatty watch cannot queue extra work.
 */
class RefreshListenerService : WearableListenerService() {
    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path == DataLayerPaths.REFRESH) SyncWorker.syncNow(this)
    }
}
