package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.core.state.LoadState
import com.example.mimeproductivity.data.GuideRepository
import com.example.mimeproductivity.data.remote.dto.ProgressRequest
import com.example.mimeproductivity.model.GuideArticle
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.model.GuideProgress
import com.example.mimeproductivity.model.GuideStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// TODO: the PRD does not name the fields of steps or modules, so no content can be mapped yet.
class ApiGuideRepository(private val api: StockHubApi) : GuideRepository {
    private val state = MutableStateFlow(LoadState.ERROR)
    override val loadState: StateFlow<LoadState> = state.asStateFlow()

    private val done = MutableStateFlow(emptySet<String>())
    override val doneTasks: StateFlow<Set<String>> = done.asStateFlow()
    override val steps: StateFlow<List<GuideStep>> = MutableStateFlow(emptyList<GuideStep>())
    override val modules: Flow<List<GuideModule>> = flowOf(emptyList())
    override val progress: Flow<GuideProgress> = done.map { GuideProgress.of(steps.value, it) }

    override suspend fun refresh() {
        state.value = LoadState.ERROR
    }

    override fun article(moduleId: String): GuideArticle? = null

    override suspend fun markModuleDone(id: String) = send("ARTICLE", id, true)

    override suspend fun setTaskDone(id: String, done: Boolean) {
        send("STEP", id, done)
        this.done.update { if (done) it + id else it - id }
    }

    private suspend fun send(type: String, key: String, done: Boolean) {
        val request = ProgressRequest(type, key, if (done) "SELESAI" else "BELUM")
        apiAction { api.guideProgress(request) }.getOrThrow()
    }
}
