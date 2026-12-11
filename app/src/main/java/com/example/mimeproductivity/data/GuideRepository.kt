package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.model.GuideProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// One copy for the whole app process, so Home, Guide, the steps checklist and the reader agree.
// TODO: back this with Room + PATCH /guides/progress; progress is lost when the process ends.
object GuideRepository {
    private val _doneModules = MutableStateFlow(emptySet<String>())
    val doneModules: StateFlow<Set<String>> = _doneModules.asStateFlow()

    private val _doneTasks = MutableStateFlow(emptySet<String>())
    val doneTasks: StateFlow<Set<String>> = _doneTasks.asStateFlow()

    val steps = DummyGuideSteps.steps

    val modules: Flow<List<GuideModule>> = doneModules.map { done ->
        DummyGuideData.modules.map {
            if (it.id in done) it.copy(progress = GuideModule.COMPLETE) else it
        }
    }

    val progress: Flow<GuideProgress> = doneTasks.map { done -> GuideProgress.of(steps, done) }

    fun module(id: String) = DummyGuideData.modules.find { it.id == id }

    fun markModuleDone(id: String) {
        _doneModules.update { it + id }
    }

    fun setTaskDone(id: String, done: Boolean) {
        _doneTasks.update { if (done) it + id else it - id }
    }
}
