package io.github.acxxcxx.zecwear.wear.theme

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.edit

/** Remembers the chosen [WatchTheme] on the watch. Holds no wallet data. */
class ThemeStore private constructor(
    context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val current = mutableStateOf(WatchTheme.fromId(prefs.getString(KEY_THEME, null)))

    /** The chosen theme. Observable from Compose. */
    val theme: State<WatchTheme> get() = current

    fun select(theme: WatchTheme) {
        prefs.edit { putString(KEY_THEME, theme.id) }
        current.value = theme
    }

    companion object {
        private const val PREFS_NAME = "zecwear_watch"
        private const val KEY_THEME = "theme"

        @Volatile
        private var instance: ThemeStore? = null

        fun get(context: Context): ThemeStore =
            instance ?: synchronized(this) {
                instance ?: ThemeStore(context).also { instance = it }
            }
    }
}
