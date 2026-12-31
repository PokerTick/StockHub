package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.CachedTable
import com.example.mimeproductivity.data.GuideRepository
import com.example.mimeproductivity.data.Loadable
import com.example.mimeproductivity.data.remote.dto.ProgressRequest
import com.example.mimeproductivity.model.GuideArticle
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.model.GuideProgress
import com.example.mimeproductivity.model.GuideStep
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine

private class RemoteGuide {
    val steps = MutableStateFlow(emptyList<GuideStep>())
    val doneTasks = MutableStateFlow(emptySet<String>())
    val modules = MutableStateFlow(emptyList<GuideModule>())
    val articles = MutableStateFlow(emptyMap<String, GuideArticle>())
}

class ApiGuideRepository private constructor(
    private val api: StockHubApi,
    private val cache: RemoteGuide,
    private val table: CachedTable,
) : GuideRepository, Loadable by table {
    constructor(api: StockHubApi) : this(api, RemoteGuide())

    private constructor(api: StockHubApi, cache: RemoteGuide) : this(api, cache, CachedTable {
        val (steps, modules) = coroutineScope {
            val steps = async { apiCall { api.guideSteps() }.getOrThrow().steps.orEmpty() }
            val modules = async { apiCall { api.modules() }.getOrThrow().modules.orEmpty() }
            steps.await() to modules.await()
        }
        cache.steps.value = steps.map { it.toModel() }
        cache.doneTasks.value = steps.flatMap { it.tasks.orEmpty() }
            .filter { it.isCompleted == true }
            .mapNotNull { it.id }
            .toSet()
        cache.modules.value = modules.map { it.toModel() }
        cache.articles.value = modules.map { it.toArticle() }.associateBy { it.moduleId }
    })

    override val steps: StateFlow<List<GuideStep>> = cache.steps.asStateFlow()
    override val doneTasks: StateFlow<Set<String>> = cache.doneTasks.asStateFlow()
    override val modules: Flow<List<GuideModule>> = cache.modules.asStateFlow()
    override val progress: Flow<GuideProgress> = combine(steps, doneTasks, GuideProgress::of)

    override fun article(moduleId: String): GuideArticle? = cache.articles.value[moduleId]

    override suspend fun markModuleDone(id: String) = send("ARTICLE", id, true)

    override suspend fun setTaskDone(id: String, done: Boolean) = send("STEP", id, done)

    private suspend fun send(type: String, key: String, done: Boolean) {
        val request = ProgressRequest(type, key, if (done) "SELESAI" else "BELUM")
        table.write { apiAction { api.guideProgress(request) }.getOrThrow() }
    }
}
