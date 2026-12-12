package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.model.GuideProgress
import com.example.mimeproductivity.model.GuideStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// TODO: replace with Room + PATCH /guides/progress; progress is lost when the process ends.
class InMemoryGuideRepository : GuideRepository, Loadable by InMemoryLoadable() {
    private val doneModules = MutableStateFlow(emptySet<String>())

    private val _doneTasks = MutableStateFlow(emptySet<String>())
    override val doneTasks: StateFlow<Set<String>> = _doneTasks.asStateFlow()

    override val steps: StateFlow<List<GuideStep>> = MutableStateFlow(DummyGuideSteps.steps).asStateFlow()

    override val modules: Flow<List<GuideModule>> = doneModules.map { done ->
        DummyGuideData.modules.map {
            if (it.id in done) it.copy(progress = GuideModule.COMPLETE) else it
        }
    }

    override val progress: Flow<GuideProgress> = doneTasks.map { GuideProgress.of(steps.value, it) }

    override fun article(moduleId: String) = DummyArticleData.find(moduleId)

    override suspend fun markModuleDone(id: String) {
        doneModules.update { it + id }
    }

    override suspend fun setTaskDone(id: String, done: Boolean) {
        _doneTasks.update { if (done) it + id else it - id }
    }
}
