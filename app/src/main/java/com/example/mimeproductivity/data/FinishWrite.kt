package com.example.mimeproductivity.data

import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext

// Writes that failed after their screen was closed, so no screen is left to show the error.
object LostWrites {
    private val _failures = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val failures = _failures.asSharedFlow()

    fun report() {
        _failures.tryEmit(Unit)
    }
}

// Closing a screen cancels its ViewModel; a write that was already asked for must still finish.
suspend fun <T> finishWrite(write: suspend () -> T): T {
    val caller = currentCoroutineContext()[Job]
    return withContext(NonCancellable) {
        try {
            write()
        } catch (e: Exception) {
            if (caller?.isActive == false) LostWrites.report()
            throw e
        }
    }
}
