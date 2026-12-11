package com.example.mimeproductivity.ui.article

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.DummyArticleData
import com.example.mimeproductivity.data.GuideRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ArticleReaderViewModel(state: SavedStateHandle) : ViewModel() {
    private val moduleId: String = state[ArticleReaderActivity.EXTRA_MODULE_ID] ?: ""

    val module = GuideRepository.module(moduleId)
    val article = DummyArticleData.find(moduleId)

    val isDone: Flow<Boolean> = GuideRepository.doneModules.map { moduleId in it }

    fun markDone() = GuideRepository.markModuleDone(moduleId)
}
