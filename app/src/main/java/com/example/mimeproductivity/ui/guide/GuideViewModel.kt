package com.example.mimeproductivity.ui.guide

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.DummyGuideData
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.ui.article.ArticleReaderViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GuideViewModel(private val state: SavedStateHandle) : ViewModel() {
    // TODO: completion lives only in this screen until PATCH /guides/progress exists.
    private val doneIds = state.getStateFlow(KEY_DONE, arrayListOf<String>())

    val modules: Flow<List<GuideModule>> = doneIds.map { done ->
        DummyGuideData.modules.map {
            if (it.id in done) it.copy(progress = ArticleReaderViewModel.COMPLETE) else it
        }
    }

    fun markDone(moduleId: String) {
        if (moduleId !in doneIds.value) state[KEY_DONE] = ArrayList(doneIds.value + moduleId)
    }

    private companion object {
        const val KEY_DONE = "doneIds"
    }
}
