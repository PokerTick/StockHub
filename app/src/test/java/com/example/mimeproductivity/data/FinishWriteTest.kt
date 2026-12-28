package com.example.mimeproductivity.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinishWriteTest {
    @Test
    fun writeFinishesAfterTheScreenCloses() = runBlocking {
        val answered = CompletableDeferred<Unit>()
        var saved = false
        var loads = 0
        val table = CachedTable { loads++ }
        val screen = launch(start = CoroutineStart.UNDISPATCHED) {
            table.write {
                answered.await()
                saved = true
            }
        }

        screen.cancel()
        answered.complete(Unit)
        screen.join()

        assertTrue(saved)
        assertEquals(1, loads)
    }

    @Test
    fun failureAfterTheScreenClosesIsReported() = runBlocking {
        val answered = CompletableDeferred<Unit>()
        val reported = async(start = CoroutineStart.UNDISPATCHED) { LostWrites.failures.first() }
        val screen = launch(start = CoroutineStart.UNDISPATCHED) {
            runCatching {
                finishWrite {
                    answered.await()
                    error("Server refused")
                }
            }
        }

        screen.cancel()
        answered.complete(Unit)
        screen.join()

        withTimeout(1_000) { reported.await() }
    }
}
