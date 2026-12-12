package com.example.mimeproductivity.data

import kotlinx.coroutines.flow.StateFlow
import com.example.mimeproductivity.core.state.LoadState

// Screens show loading and error states from this. Refresh reports failure through loadState.
interface Loadable {
    val loadState: StateFlow<LoadState>
    suspend fun refresh()
}
