package com.example.mimeproductivity.ui.steps

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityGuideStepsBinding
import com.example.mimeproductivity.databinding.ItemGuideStepBinding
import com.example.mimeproductivity.databinding.ItemGuideTaskBinding
import com.example.mimeproductivity.model.GuideStep
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.show
import com.example.mimeproductivity.ui.common.showSaveFailed
import kotlinx.coroutines.launch

class GuideStepsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityGuideStepsBinding
    private val viewModel: GuideStepsViewModel by viewModels()
    private val stepViews = mutableMapOf<String, ItemGuideStepBinding>()
    private val taskViews = mutableMapOf<String, ItemGuideTaskBinding>()

    private var lastState: StepsState? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityGuideStepsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        binding.header.textSubtitle.setText(R.string.steps_subtitle)
        binding.header.buttonBack.setOnClickListener { finish() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.loadState.collect { binding.load.show(it, binding.scrollContent, viewModel::retry) } }
                launch {
                    viewModel.failedTask.collect { failed ->
                        val (taskId, done) = failed ?: return@collect
                        binding.root.showSaveFailed { viewModel.setTaskDone(taskId, done) }
                        // The box already flipped on tap; put it back to the stored state.
                        lastState?.let(::show)
                        viewModel.taskFailureShown()
                    }
                }
                viewModel.steps.collect(::show)
            }
        }
    }

    // The list is short, so views are built once and only their state changes.
    private fun buildSteps(steps: List<GuideStep>) {
        stepViews.clear()
        taskViews.clear()
        binding.listSteps.removeAllViews()
        steps.forEachIndexed { index, step ->
            val item = ItemGuideStepBinding.inflate(layoutInflater, binding.listSteps, true)
            item.textNumber.text = getString(R.string.steps_number, index + 1)
            item.textTitle.text = step.title
            item.textSummary.text = step.summary
            item.header.setOnClickListener { viewModel.toggleExpanded(step.id) }
            step.tasks.forEach { task ->
                val row = ItemGuideTaskBinding.inflate(layoutInflater, item.listTasks, true)
                row.checkTask.text = task.title
                // Views share ids across steps, so restored view state would mix them up.
                row.checkTask.isSaveEnabled = false
                row.checkTask.setOnClickListener {
                    viewModel.setTaskDone(task.id, row.checkTask.isChecked)
                }
                taskViews[task.id] = row
            }
            stepViews[step.id] = item
        }
    }

    private fun show(state: StepsState) {
        lastState = state
        val steps = state.steps.map { it.step }
        if (steps.map { it.id } != stepViews.keys.toList()) buildSteps(steps)
        binding.progress.progress = state.percent
        binding.textPercent.text = getString(R.string.steps_percent, state.percent)
        binding.textCount.text = resources.getQuantityString(
            R.plurals.steps_count, state.steps.size, state.completeSteps, state.steps.size
        )
        binding.progress.contentDescription = binding.textPercent.text
        state.steps.forEach { stepState ->
            val item = stepViews[stepState.step.id] ?: return@forEach
            val total = stepState.step.tasks.size
            item.textProgress.text = resources.getQuantityString(
                R.plurals.steps_task_count, total, stepState.doneCount, total
            )
            item.textNumber.isVisible = !stepState.isComplete
            item.iconDone.isVisible = stepState.isComplete
            item.listTasks.isVisible = stepState.expanded
            item.iconExpand.rotation = if (stepState.expanded) 180f else 0f
            item.header.contentDescription = resources.getQuantityString(
                if (stepState.expanded) R.plurals.steps_collapse else R.plurals.steps_expand,
                total, stepState.step.title, stepState.doneCount, total,
            )
            stepState.step.tasks.forEach { task ->
                taskViews[task.id]?.checkTask?.isChecked = task.id in stepState.doneIds
            }
        }
    }
}
