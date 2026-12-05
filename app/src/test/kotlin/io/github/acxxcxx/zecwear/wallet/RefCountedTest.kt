package io.github.acxxcxx.zecwear.wallet

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import java.io.Closeable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class RefCountedTest {
    private class Fake : Closeable {
        var closed = false

        override fun close() {
            closed = true
        }
    }

    private var opened = 0
    private val shared = RefCounted { Fake().also { opened++ } }

    @Test
    fun `users share one instance and the last release closes it`() =
        runBlocking {
            val first = shared.acquire()
            val second = shared.acquire()
            assertSame(first, second)
            assertEquals(1, opened)

            shared.release()
            assertEquals(false, first.closed)
            shared.release()
            assertTrue(first.closed)
        }

    @Test
    fun `acquiring after the last release opens a new instance`() =
        runBlocking {
            val first = shared.acquire()
            shared.release()
            val second = shared.acquire()
            assertTrue(first !== second)
            assertEquals(2, opened)
            shared.release()
        }

    @Test
    fun `use releases even when the block fails`() =
        runBlocking {
            var held: Fake? = null
            assertFailsWith<CancellationException> {
                shared.use {
                    held = it
                    throw CancellationException("stopped")
                }
            }
            assertTrue(held!!.closed)
        }

    @Test
    fun `release without acquire is an error`() =
        runBlocking {
            assertFailsWith<IllegalStateException> { shared.release() }
            Unit
        }
}
