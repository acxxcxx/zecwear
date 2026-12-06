package io.github.acxxcxx.zecwear.watch

import android.content.Context
import android.util.Log
import cash.z.ecc.android.sdk.Synchronizer
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import io.github.acxxcxx.zecwear.shared.DataLayerPaths
import io.github.acxxcxx.zecwear.shared.SummaryCodec
import io.github.acxxcxx.zecwear.shared.WalletSummary
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Hands the latest [WalletSummary] to the watch as one Data Layer item at [DataLayerPaths.SUMMARY].
 *
 * The item holds only what [SummaryCodec] encodes: no key, address, memo or transaction id.
 * Play services keeps the item on both devices and delivers it when the watch is next connected.
 *
 * A summary whose balances and transactions did not change is sent again only after
 * [RESEND_AFTER_SEC]: the heights move with every block, and the watch need not wake for that.
 */
class SummaryPublisher private constructor(
    context: Context,
) {
    private val dataClient = Wearable.getDataClient(context.applicationContext)
    private val lock = Mutex()
    private var lastContent: WalletSummary? = null
    private var lastSentAtSec = 0L

    /**
     * Sends [summary] unless it repeats the last one. With [force], as after a refresh the user
     * asked for, it is sent anyway so the watch learns that its data is current.
     * Returns true if it was handed to Play services.
     */
    suspend fun publish(
        summary: WalletSummary,
        force: Boolean = false,
    ): Boolean =
        lock.withLock {
            val content = summary.copy(syncHeight = 0L, networkHeight = 0L, updatedAtEpochSec = 0L)
            val fresh = summary.updatedAtEpochSec - lastSentAtSec < RESEND_AFTER_SEC
            if (!force && content == lastContent && fresh) return@withLock false
            val request =
                PutDataRequest
                    .create(DataLayerPaths.SUMMARY)
                    .setData(SummaryCodec.encode(summary))
                    .setUrgent()
            try {
                dataClient.putDataItem(request).await()
            } catch (e: ApiException) {
                // No watch app or no Wear OS support on this phone: nothing to deliver to.
                Log.i(TAG, "summary not sent, status ${e.statusCode}")
                return@withLock false
            }
            lastContent = content
            lastSentAtSec = summary.updatedAtEpochSec
            true
        }

    /** Publishes a fresh summary each time [synchronizer] reaches the chain tip, until cancelled. */
    suspend fun publishWhileSynced(synchronizer: Synchronizer) {
        combine(synchronizer.status, synchronizer.walletBalances, synchronizer.allTransactions) { status, _, _ ->
            status == Synchronizer.Status.SYNCED
        }.filter { it }
            .collectLatest { synchronizer.watchSummary(nowEpochSec())?.let { publish(it) } }
    }

    companion object {
        private const val TAG = "SummaryPublisher"
        private const val RESEND_AFTER_SEC = 15L * 60L

        @Volatile
        private var instance: SummaryPublisher? = null

        fun get(context: Context): SummaryPublisher =
            instance ?: synchronized(this) {
                instance ?: SummaryPublisher(context).also { instance = it }
            }
    }
}

/** Wall-clock time in seconds, as the summary carries it. */
fun nowEpochSec(): Long = System.currentTimeMillis() / MILLIS_PER_SEC

private const val MILLIS_PER_SEC = 1_000L

private suspend fun <T> Task<T>.await(): T =
    suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            val error = task.exception
            when {
                task.isCanceled -> cont.cancel()
                error != null -> cont.resumeWithException(error)
                else -> cont.resume(task.result)
            }
        }
    }
