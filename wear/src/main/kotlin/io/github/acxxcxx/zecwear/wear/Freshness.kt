package io.github.acxxcxx.zecwear.wear

/** Unit used to say how old the summary is. */
enum class AgeUnit { JUST_NOW, MINUTES, HOURS, DAYS }

/**
 * How long ago the phone took the summary, rounded down to one unit.
 *
 * [stale] is true from [STALE_AFTER_SEC] on. The phone syncs about every 30 minutes, and some
 * phones delay background work to about an hour, so two hours without news means something is
 * wrong: the phone is off, offline, or its background sync stopped.
 */
data class Age(
    val unit: AgeUnit,
    val value: Long,
    val stale: Boolean,
)

const val STALE_AFTER_SEC: Long = 2L * 60L * 60L

private const val SEC_PER_MINUTE = 60L
private const val SEC_PER_HOUR = 60L * SEC_PER_MINUTE
private const val SEC_PER_DAY = 24L * SEC_PER_HOUR

/** Age of a summary taken at [updatedAtEpochSec], seen at [nowEpochSec]. A clock that runs behind counts as fresh. */
fun ageOf(
    updatedAtEpochSec: Long,
    nowEpochSec: Long,
): Age {
    val seconds = (nowEpochSec - updatedAtEpochSec).coerceAtLeast(0L)
    val stale = seconds >= STALE_AFTER_SEC
    return when {
        seconds < SEC_PER_MINUTE -> Age(AgeUnit.JUST_NOW, 0L, stale)
        seconds < SEC_PER_HOUR -> Age(AgeUnit.MINUTES, seconds / SEC_PER_MINUTE, stale)
        seconds < SEC_PER_DAY -> Age(AgeUnit.HOURS, seconds / SEC_PER_HOUR, stale)
        else -> Age(AgeUnit.DAYS, seconds / SEC_PER_DAY, stale)
    }
}
