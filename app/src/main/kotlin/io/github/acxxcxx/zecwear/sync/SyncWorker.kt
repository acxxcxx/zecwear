package io.github.acxxcxx.zecwear.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.acxxcxx.zecwear.wallet.ViewOnlyWallet
import io.github.acxxcxx.zecwear.wallet.awaitSynced
import io.github.acxxcxx.zecwear.watch.SummaryPublisher
import io.github.acxxcxx.zecwear.watch.nowEpochSec
import io.github.acxxcxx.zecwear.watch.watchSummary
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.minutes

/**
 * Brings the watched account up to the chain tip, hands the new summary to the watch, then lets
 * the synchronizer close again.
 *
 * Scanned blocks are kept in the SDK database, so a run that times out is not wasted: the next
 * run continues where it stopped.
 */
class SyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val wallet = ViewOnlyWallet.get(applicationContext)
        if (!wallet.isImported) return Result.success()
        val reachedTip =
            wallet.use { synchronizer ->
                val synced = withTimeoutOrNull(RUN_TIMEOUT) { synchronizer.awaitSynced() } != null
                if (synced) {
                    synchronizer
                        .watchSummary(nowEpochSec())
                        ?.let { SummaryPublisher.get(applicationContext).publish(it) }
                }
                synced
            }
        return if (reachedTip) {
            wallet.recordSynced(System.currentTimeMillis())
            Result.success()
        } else {
            Result.retry()
        }
    }

    companion object {
        /** WorkManager stops a worker after 10 minutes; finish before that. */
        private val RUN_TIMEOUT = 9.minutes
        private const val PERIODIC_NAME = "zecwear-sync"
        private const val ONE_TIME_NAME = "zecwear-sync-now"
        private const val INTERVAL_MINUTES = 30L
        private const val BACKOFF_MINUTES = 5L

        private val constraints =
            Constraints
                .Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

        /** Starts the periodic sync. Safe to call on every app start: an existing schedule is kept. */
        fun schedule(context: Context) {
            val request =
                PeriodicWorkRequestBuilder<SyncWorker>(INTERVAL_MINUTES, TimeUnit.MINUTES)
                    .setConstraints(constraints)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
                    .build()
            WorkManager
                .getInstance(context)
                .enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        /** Asks for one sync as soon as the network allows. */
        fun syncNow(context: Context) {
            val request =
                OneTimeWorkRequestBuilder<SyncWorker>()
                    .setConstraints(
                        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
                    ).build()
            WorkManager
                .getInstance(context)
                .enqueueUniqueWork(ONE_TIME_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
