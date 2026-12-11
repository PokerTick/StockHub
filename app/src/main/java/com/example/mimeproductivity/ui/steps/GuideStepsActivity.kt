package com.example.mimeproductivity.ui.steps

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.data.DummyGuideSteps
import com.example.mimeproductivity.databinding.ActivityGuideStepsBinding
import com.example.mimeproductivity.databinding.ItemGuideStepBinding
import com.example.mimeproductivity.databinding.ItemGuideTaskBinding
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import kotlinx.coroutines.launch

class GuideStepsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityGuideStepsBinding
    private val viewModel: GuideStepsViewModel by viewModels()
    private val stepViews = mutableMapOf<String, ItemGuideStepBinding>()
    private val taskViews = mutableMapOf<String, ItemGuideTaskBinding>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityGuideStepsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        binding.header.textSubtitle.setText(R.string.steps_subtitle)
        binding.header.buttonBack.setOnClickListener { finish() }

        // The list is short and fixed, so views are built once and only their state changes.
        DummyGuideSteps.steps.forEachIndexed { index, step ->
            val item = ItemGuideStepBinding.inflate(layoutInflater, binding.listSteps, true)
            item.textNumber.text = getString(R.string.steps_number, index + 1)
            item.textTitle.text = step.title
            item.textSummary.text = step.summary
            item.header.setOnClickListener { viewModel.toggleExpanded(step.id) }
            step.tasks.forEach { task ->
                val row = ItemGuideTaskBinding.inflate(layoutInflater, item.listTasks, true)
                row.checkTask.text = task.title
                row.checkTask.setOnClickListener {
                    viewModel.setTaskDone(task.id, row.checkTask.isChecked)
                }
                taskViews[task.id] = row
            }
            stepViews[step.id] = item
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.steps.collect(::show)
            }
        }
    }

    private fun show(state: StepsState) {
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
