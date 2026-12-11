package com.example.mimeproductivity.ui.article

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.DummyArticleData
import com.example.mimeproductivity.data.DummyGuideData

class ArticleReaderViewModel(private val state: SavedStateHandle) : ViewModel() {
    private val moduleId: String = state[ArticleReaderActivity.EXTRA_MODULE_ID] ?: ""

    val module = DummyGuideData.modules.find { it.id == moduleId }
    val article = DummyArticleData.find(moduleId)

    val isDone = state.getStateFlow(KEY_DONE, state[ArticleReaderActivity.EXTRA_DONE] ?: false)

    fun markDone() {
        state[KEY_DONE] = true
    }

    companion object {
        const val COMPLETE = 100
        private const val KEY_DONE = "done"
    }
}
