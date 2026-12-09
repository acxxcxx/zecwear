package io.github.acxxcxx.zecwear.wear

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.edit
import io.github.acxxcxx.zecwear.shared.SettingsCodec
import io.github.acxxcxx.zecwear.shared.WatchSettings

/**
 * The display settings the phone sent, kept on the watch. Holds no wallet data.
 *
 * Until the phone sends any, the defaults of [WatchSettings] apply.
 */
class WatchSettingsStore private constructor(
    context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val current = mutableStateOf(load())

    /** The current settings. Observable from Compose. */
    val settings: State<WatchSettings> get() = current

    /**
     * Decodes [bytes] from the phone and keeps them.
     * Returns false and keeps the old settings if they do not decode.
     */
    fun save(bytes: ByteArray): Boolean {
        val settings = SettingsCodec.decode(bytes) ?: return false
        prefs.edit {
            putInt(KEY_REVEAL_SECONDS, settings.revealSeconds)
            putBoolean(KEY_SHOW_AMOUNT, settings.showAmountInNotification)
        }
        current.value = settings
        return true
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
