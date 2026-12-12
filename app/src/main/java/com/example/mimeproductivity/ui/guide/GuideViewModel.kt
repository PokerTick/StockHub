package com.example.mimeproductivity.ui.guide

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.GuideCategory
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.model.GuideProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class GuideViewModel(private val state: SavedStateHandle) : ViewModel() {
    val category: StateFlow<GuideCategory?> = state.getStateFlow(KEY_CATEGORY, null)

    val modules: Flow<List<GuideModule>> =
        combine(Repositories.guide.modules, category) { all, selected ->
            all.filter { selected == null || it.category == selected }
        }

    val loadState = Repositories.guide.loadState

    val progress: Flow<GuideProgress> = Repositories.guide.progress

    fun retry() {
        viewModelScope.launch { Repositories.guide.refresh() }
    }

    // Tapping the selected category again clears the filter, like a toggle chip.
    fun toggleCategory(value: GuideCategory) {
        state[KEY_CATEGORY] = if (category.value == value) null else value
    }

    private companion object {
        const val KEY_CATEGORY = "category"
    }
}
