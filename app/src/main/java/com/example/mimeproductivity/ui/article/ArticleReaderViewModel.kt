package com.example.mimeproductivity.ui.article

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import com.example.mimeproductivity.core.state.LoadState
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.GuideArticle
import com.example.mimeproductivity.model.GuideModule

data class ArticleState(val load: LoadState, val module: GuideModule?, val article: GuideArticle?)

class ArticleReaderViewModel(state: SavedStateHandle) : ViewModel() {
    private val moduleId: String = state[ArticleReaderActivity.EXTRA_MODULE_ID] ?: ""

    val uiState = combine(Repositories.guide.loadState, Repositories.guide.modules) { load, all ->
        ArticleState(load, all.find { it.id == moduleId }, Repositories.guide.article(moduleId))
    }

    val saving = SaveAction(viewModelScope)

    fun markDone() = saving.run { Repositories.guide.markModuleDone(moduleId) }

    fun retry() {
        viewModelScope.launch { Repositories.guide.refresh() }
    }
}
