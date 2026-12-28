package com.example.mimeproductivity.data

import com.example.mimeproductivity.core.state.LoadState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Screens read current values directly, so the repositories keep a copy of the database in memory.
// One lock for reads and writes keeps a late reload from putting old rows back.
class CachedTable(private val load: suspend () -> Unit) : Loadable {
    private val state = MutableStateFlow(LoadState.LOADING)
    override val loadState = state.asStateFlow()
    private val lock = Mutex()

    override suspend fun refresh() = lock.withLock { reload() }

    // alsoReload is for another table the change touches; both load at once to keep saving short.
    suspend fun write(alsoReload: suspend () -> Unit = {}, change: suspend () -> Unit) = finishWrite {
        lock.withLock {
            change()
            coroutineScope {
                launch { alsoReload() }
                reload()
            }
        }
    }

    private suspend fun reload() {
        state.value = try {
            load()
            LoadState.READY
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadState.ERROR
        }
    }
}
