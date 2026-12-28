package com.example.mimeproductivity.ui.guide

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.GuideCategory
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.model.GuideProgress
import com.example.mimeproductivity.model.recommendedFor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class GuideViewModel(private val state: SavedStateHandle) : ViewModel() {
    val category: StateFlow<GuideCategory?> = state.getStateFlow(KEY_CATEGORY, null)

    private val expanded = state.getStateFlow(KEY_EXPANDED, false)

    // A category filter always shows every match; the popular limit applies to the full list only.
    val stage: Flow<Boolean?> = Repositories.session.profile.map { it.hasBusiness }
    private val ordered = combine(Repositories.guide.modules, stage) { all, running ->
        all.recommendedFor(running)
    }
    val modules: Flow<List<GuideModule>> =
        combine(ordered, category, expanded) { all, selected, showAll ->
            when {
                selected != null -> all.filter { it.category == selected }
                showAll -> all
                else -> all.take(POPULAR_COUNT)
            }
        }

    val showingAll: Flow<Boolean> =
        combine(category, expanded) { selected, showAll -> selected == null && showAll }

    fun toggleShowAll() {
        state[KEY_EXPANDED] = category.value != null || !expanded.value
        state[KEY_CATEGORY] = null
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
        const val KEY_EXPANDED = "expanded"
        const val POPULAR_COUNT = 3
    }
}
