package com.example.mimeproductivity.ui.steps

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.GuideRepository
import com.example.mimeproductivity.model.GuideStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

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
        state.getStateFlow(KEY_EXPANDED, GuideRepository.steps.firstOrNull()?.id)

    val steps: Flow<StepsState> = combine(GuideRepository.doneTasks, expandedId) { done, expanded ->
        StepsState(GuideRepository.steps.map { StepState(it, done, it.id == expanded) })
    }

    // One open step at a time keeps the list short on small screens.
    fun toggleExpanded(stepId: String) {
        state[KEY_EXPANDED] = if (expandedId.value == stepId) null else stepId
    }

    fun setTaskDone(taskId: String, done: Boolean) = GuideRepository.setTaskDone(taskId, done)

    private companion object {
        const val KEY_EXPANDED = "expandedId"
    }
}
