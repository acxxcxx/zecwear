package io.github.acxxcxx.zecwear.wallet

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable

/**
 * One [Closeable] shared by several users, opened on first use and closed after the last.
 *
 * The SDK allows only one open synchronizer per wallet alias in a process, so the screen and
 * the background sync must share the same instance instead of opening their own.
 */
class RefCounted<T : Closeable>(
    private val open: suspend () -> T,
) {
    private val mutex = Mutex()
    private var value: T? = null
    private var users = 0

    /** Returns the shared instance, opening it if nobody holds it. Pair with [release]. */
    suspend fun acquire(): T =
        mutex.withLock {
            val current = value ?: open().also { value = it }
            users++
            current
        }

    /** Gives back one [acquire]. The instance is closed when the last user releases it. */
    suspend fun release() {
        mutex.withLock {
            check(users > 0) { "release() without acquire()" }
            users--
            if (users == 0) {
                value?.close()
                value = null
            }
        }
    }

    /** Runs [block] with the shared instance and releases it afterwards, even on cancellation. */
    suspend fun <R> use(block: suspend (T) -> R): R {
        val current = acquire()
        try {
            return block(current)
        } finally {
            withContext(NonCancellable) { release() }
        }
    }
}
