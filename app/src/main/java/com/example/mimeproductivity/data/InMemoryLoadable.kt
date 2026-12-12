package com.example.mimeproductivity.data

import kotlinx.coroutines.flow.MutableStateFlow
import com.example.mimeproductivity.core.state.LoadState

// Data held in memory is always ready.
class InMemoryLoadable : Loadable {
    override val loadState = MutableStateFlow(LoadState.READY)
    override suspend fun refresh() = Unit
}
