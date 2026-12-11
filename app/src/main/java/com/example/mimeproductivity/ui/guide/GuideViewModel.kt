package com.example.mimeproductivity.ui.guide

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.DummyGuideData
import com.example.mimeproductivity.model.GuideCategory
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.ui.article.ArticleReaderViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

class GuideViewModel(private val state: SavedStateHandle) : ViewModel() {
    // TODO: completion lives only in this screen until PATCH /guides/progress exists.
    private val doneIds = state.getStateFlow(KEY_DONE, arrayListOf<String>())

    val category: StateFlow<GuideCategory?> = state.getStateFlow(KEY_CATEGORY, null)

    val modules: Flow<List<GuideModule>> = combine(doneIds, category) { done, selected ->
        DummyGuideData.modules
            .filter { selected == null || it.category == selected }
            .map { if (it.id in done) it.copy(progress = ArticleReaderViewModel.COMPLETE) else it }
    }

    // Tapping the selected category again clears the filter, like a toggle chip.
    fun toggleCategory(value: GuideCategory) {
        state[KEY_CATEGORY] = if (category.value == value) null else value
    }

    fun markDone(moduleId: String) {
        if (moduleId !in doneIds.value) state[KEY_DONE] = ArrayList(doneIds.value + moduleId)
    }

    private companion object {
        const val KEY_DONE = "doneIds"
        const val KEY_CATEGORY = "category"
    }
}
