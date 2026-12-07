package io.github.acxxcxx.zecwear.watch

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import io.github.acxxcxx.zecwear.shared.DataLayerPaths
import io.github.acxxcxx.zecwear.shared.SettingsCodec
import io.github.acxxcxx.zecwear.shared.WatchSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The watch display settings the user picks on the phone, kept on the phone and handed to the
 * watch as one Data Layer item at [DataLayerPaths.SETTINGS].
 *
 * Holds no wallet data, only what [SettingsCodec] encodes. Play services keeps the item and
 * delivers it to a watch that connects later, so it is written only when the user changes it.
 */
class WatchSettingsStore private constructor(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val current = MutableStateFlow(load())

    val settings: StateFlow<WatchSettings> = current.asStateFlow()

    fun selectRevealSeconds(seconds: Int) = update(current.value.copy(revealSeconds = seconds))

    /** Whether the watch's "incoming payment" notification may show the amount. Off by default. */
    fun setShowAmountInNotification(show: Boolean) = update(current.value.copy(showAmountInNotification = show))

    private fun update(settings: WatchSettings) {
        prefs.edit {
            putInt(KEY_REVEAL_SECONDS, settings.revealSeconds)
            putBoolean(KEY_SHOW_AMOUNT, settings.showAmountInNotification)
        }
        current.value = settings
        val request =
            PutDataRequest
                .create(DataLayerPaths.SETTINGS)
                .setData(SettingsCodec.encode(settings))
                .setUrgent()
        Wearable
            .getDataClient(appContext)
            .putDataItem(request)
            // No watch app or no Wear OS support on this phone: the setting still applies later.
            .addOnFailureListener { Log.i(TAG, "settings not sent: ${it.javaClass.simpleName}") }
    }

    private fun load(): WatchSettings {
        val stored = prefs.getInt(KEY_REVEAL_SECONDS, WatchSettings.DEFAULT_REVEAL_SECONDS)
        val inRange = stored in WatchSettings.MIN_REVEAL_SECONDS..WatchSettings.MAX_REVEAL_SECONDS
        return WatchSettings(
            revealSeconds = if (inRange) stored else WatchSettings.DEFAULT_REVEAL_SECONDS,
            showAmountInNotification = prefs.getBoolean(KEY_SHOW_AMOUNT, false),
        )
    }

    companion object {
        private const val TAG = "WatchSettings"
        private const val PREFS_NAME = "zecwear_watch_settings"
        private const val KEY_REVEAL_SECONDS = "reveal_seconds"
        private const val KEY_SHOW_AMOUNT = "show_amount_in_notification"

        @Volatile
        private var instance: WatchSettingsStore? = null

        fun get(context: Context): WatchSettingsStore =
            instance ?: synchronized(this) {
                instance ?: WatchSettingsStore(context).also { instance = it }
            }
    }
}
