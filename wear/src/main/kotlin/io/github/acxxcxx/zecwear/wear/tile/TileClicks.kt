package io.github.acxxcxx.zecwear.wear.tile

/** What a tap on the Tile asks for. */
enum class TileAction(
    val prefix: String,
) {
    SHOW("show"),
    HIDE("hide"),
    REFRESH("refresh"),
}

/**
 * Clickable ids carry the serial of the Tile they were drawn in, as `<action>#<serial>`.
 *
 * The watch repeats the last clicked id in later Tile requests, also in those that only redraw
 * the Tile after new data arrived. Accepting a click only when its serial is the one of the Tile
 * on screen means each tap acts once, and an old "show" tap can never reveal the balance again
 * by itself.
 */
object TileClicks {
    private const val SEPARATOR = '#'

    fun id(
        action: TileAction,
        serial: Long,
    ): String = "${action.prefix}$SEPARATOR$serial"

    /** The action of [clickableId] if it was drawn in the Tile with [currentSerial], else null. */
    fun parse(
        clickableId: String?,
        currentSerial: Long,
    ): TileAction? {
        val id = clickableId.orEmpty()
        val serial = id.substringAfter(SEPARATOR, "").toLongOrNull()
        val prefix = id.substringBefore(SEPARATOR)
        return TileAction.entries.firstOrNull { it.prefix == prefix }?.takeIf { serial == currentSerial }
    }
}
