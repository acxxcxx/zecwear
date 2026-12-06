package io.github.acxxcxx.zecwear.wear

import android.content.Context
import com.google.android.gms.wearable.Wearable
import io.github.acxxcxx.zecwear.shared.DataLayerPaths

/** Outcome of a refresh request, as the watch screen reports it. */
enum class RefreshResult { SENT, NO_PHONE, FAILED }

/**
 * Asks the phone to sync now by sending an empty message to [DataLayerPaths.REFRESH] on every
 * connected node. The phone answers with a new summary once its sync reaches the chain tip.
 */
object RefreshRequester {
    fun request(
        context: Context,
        onResult: (RefreshResult) -> Unit,
    ) {
        val appContext = context.applicationContext
        Wearable
            .getNodeClient(appContext)
            .connectedNodes
            .addOnSuccessListener { nodes ->
                if (nodes.isEmpty()) {
                    onResult(RefreshResult.NO_PHONE)
                    return@addOnSuccessListener
                }
                val messages = Wearable.getMessageClient(appContext)
                var pending = nodes.size
                var anySent = false
                nodes.forEach { node ->
                    messages
                        .sendMessage(node.id, DataLayerPaths.REFRESH, ByteArray(0))
                        .addOnCompleteListener { task ->
                            anySent = anySent || task.isSuccessful
                            pending -= 1
                            if (pending == 0) onResult(if (anySent) RefreshResult.SENT else RefreshResult.FAILED)
                        }
                }
            }.addOnFailureListener { onResult(RefreshResult.FAILED) }
    }
}
