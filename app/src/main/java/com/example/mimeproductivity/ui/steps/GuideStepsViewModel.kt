package com.example.mimeproductivity.ui.steps

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.GuideStep
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class StepState(val step: GuideStep, val doneIds: Set<String>, val expanded: Boolean) {
    val doneCount get() = step.tasks.count { it.id in doneIds }
    val isComplete get() = doneCount == step.tasks.size
}

data class StepsState(val steps: List<StepState>) {
    val totalTasks get() = steps.sumOf { it.step.tasks.size }
    val doneTasks get() = steps.sumOf { it.doneCount }
    val completeSteps get() = steps.count { it.isComplete }
    val percent get() = if (totalTasks == 0) 0 else doneTasks * 100 / totalTasks
}

class GuideStepsViewModel(private val state: SavedStateHandle) : ViewModel() {
    private val expandedId: StateFlow<String?> =
        state.getStateFlow(KEY_EXPANDED, Repositories.guide.steps.value.firstOrNull()?.id)

    val steps: Flow<StepsState> = combine(
        Repositories.guide.steps, Repositories.guide.doneTasks, expandedId,
    ) { all, done, expanded ->
        StepsState(all.map { StepState(it, done, it.id == expanded) })
    }

    val loadState = Repositories.guide.loadState

    private val _taskFailed = MutableStateFlow(false)
    val taskFailed = _taskFailed.asStateFlow()

    fun taskFailureShown() {
        _taskFailed.value = false
    }

    fun retry() {
        viewModelScope.launch { Repositories.guide.refresh() }
    }

    // One open step at a time keeps the list short on small screens.
    fun toggleExpanded(stepId: String) {
        state[KEY_EXPANDED] = if (expandedId.value == stepId) null else stepId
    }

    fun setTaskDone(taskId: String, done: Boolean) {
        viewModelScope.launch {
            try {
                Repositories.guide.setTaskDone(taskId, done)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _taskFailed.value = true
            }
        }
    }

    private companion object {
        const val KEY_EXPANDED = "expandedId"
    }
}
