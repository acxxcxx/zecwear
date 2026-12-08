package io.github.acxxcxx.zecwear.wear.theme

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import io.github.acxxcxx.zecwear.wear.R

/**
 * Colours of one watch theme, as resources. The emblem colour carries its own alpha, kept low so
 * the balance stays readable on top of it.
 */
data class ThemePalette(
    @param:ColorRes val background: Int,
    @param:ColorRes val content: Int,
    @param:ColorRes val muted: Int,
    @param:ColorRes val button: Int,
    @param:ColorRes val buttonContent: Int,
    @param:ColorRes val emblem: Int,
)

/**
 * A colour scheme for the watch screen.
 *
 * [id] is what gets stored, so it must never change once released; the display name comes from
 * [label].
 */
enum class WatchTheme(
    val id: String,
    @param:StringRes val label: Int,
    val palette: ThemePalette,
) {
    /** Stored as "zcash" because that id shipped in 0.1.0-alpha.1; only the name changed. */
    AMBER(
        "zcash",
        R.string.theme_amber,
        ThemePalette(
            R.color.amber_background,
            R.color.amber_content,
            R.color.amber_muted,
            R.color.amber_button,
            R.color.amber_button_content,
            R.color.amber_emblem,
        ),
    ),
    MIDNIGHT(
        "midnight",
        R.string.theme_midnight,
        ThemePalette(
            R.color.midnight_background,
            R.color.midnight_content,
            R.color.midnight_muted,
            R.color.midnight_button,
            R.color.midnight_button_content,
            R.color.midnight_emblem,
        ),
    ),
    SHIELDED(
        "shielded",
        R.string.theme_shielded,
        ThemePalette(
            R.color.shielded_background,
            R.color.shielded_content,
            R.color.shielded_muted,
            R.color.shielded_button,
            R.color.shielded_button_content,
            R.color.shielded_emblem,
        ),
    ),
    PAPER(
        "paper",
        R.string.theme_paper,
        ThemePalette(
            R.color.paper_background,
            R.color.paper_content,
            R.color.paper_muted,
            R.color.paper_button,
            R.color.paper_button_content,
            R.color.paper_emblem,
        ),
    ),
    ;

    /** The theme after this one, wrapping around, for the cycle button. */
    fun next(): WatchTheme = entries[(ordinal + 1) % entries.size]

    companion object {
        val DEFAULT = AMBER

        /** Finds a stored theme; unknown or missing ids fall back to [DEFAULT]. */
        fun fromId(id: String?): WatchTheme = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
