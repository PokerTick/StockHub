package com.example.mimeproductivity.ui.guide

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityGuideBinding
import com.example.mimeproductivity.model.GuideCategory
import com.example.mimeproductivity.model.GuideProgress
import com.example.mimeproductivity.ui.article.ArticleReaderActivity
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.padForMainScreen
import com.example.mimeproductivity.ui.common.setUpHeader
import com.example.mimeproductivity.ui.common.setUpTabs
import com.example.mimeproductivity.ui.common.show
import com.example.mimeproductivity.ui.steps.GuideStepsActivity
import kotlinx.coroutines.launch

class GuideActivity : AppCompatActivity() {
    private lateinit var binding: ActivityGuideBinding
    private val viewModel: GuideViewModel by viewModels()
    private val adapter = GuideModuleAdapter { module ->
        startActivity(ArticleReaderActivity.intent(this, module.id))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityGuideBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForMainScreen(binding.nav.root)
        setUpTabs(binding.nav, R.id.nav_guide)
        setUpHeader(binding.header)

        binding.listModules.adapter = adapter
        binding.buttonSeeAll.setOnClickListener { viewModel.toggleShowAll() }
        binding.buttonBack.setOnClickListener { finish() }
        binding.cardProgress.setOnClickListener {
            startActivity(Intent(this, GuideStepsActivity::class.java))
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.modules.collect {
                        adapter.submitList(it)
                        binding.textNoModules.isVisible = it.isEmpty()
                    }
                }
                launch { viewModel.progress.collect(::showProgress) }
                launch {
                    viewModel.showingAll.collect {
                        binding.buttonSeeAll.setText(
                            if (it) R.string.guide_see_less else R.string.guide_see_all
                        )
                    }
                }
                launch {
                    viewModel.stage.collect { running ->
                        binding.textRecommended.isVisible = running != null
                        if (running != null) {
                            binding.textRecommended.setText(
                                if (running) R.string.guide_order_running else R.string.guide_order_new
                            )
                        }
                    }
                }
                launch { viewModel.loadState.collect { binding.load.show(it, binding.scrollContent, viewModel::retry) } }
                viewModel.category.collect(::showCategories)
            }
        }
        binding.textCategoryCount.text =
            GuideCategory.entries.size.let {
                resources.getQuantityString(R.plurals.guide_categories_count, it, it)
            }
        categoryCards.forEach { (card, category) ->
            card.root.setOnClickListener { viewModel.toggleCategory(category) }
        }
        // TODO: notifications.
    }

    private val categoryCards by lazy {
        listOf(
            binding.categoryLegal to GuideCategory.LEGAL,
            binding.categoryMarketing to GuideCategory.MARKETING,
            binding.categoryFinance to GuideCategory.FINANCE,
            binding.categoryOperations to GuideCategory.OPERATIONS,
            binding.categorySupplyChain to GuideCategory.SUPPLY_CHAIN,
            binding.categoryManagement to GuideCategory.MANAGEMENT,
        )
    }

    private fun showProgress(progress: GuideProgress) {
        binding.textProgressCount.text = resources.getQuantityString(
            R.plurals.guide_progress_count, progress.totalSteps,
            progress.completeSteps, progress.totalSteps,
        )
        binding.progressGuide.progress = progress.percent
        binding.textProgressDone.text = getString(R.string.guide_progress_done, progress.percent)
        binding.progressGuide.contentDescription = binding.textProgressDone.text
        binding.textProgressLeft.text = resources.getQuantityString(
            R.plurals.guide_progress_left, progress.stepsLeft, progress.stepsLeft
        )
    }

    private fun showCategories(selected: GuideCategory?) {
        categoryCards.forEach { (card, category) -> card.show(category, category == selected) }
        binding.textFilter.isVisible = selected != null
        if (selected != null) {
            binding.textFilter.text =
                getString(R.string.guide_filter_active, getString(selected.nameRes()))
        }
    }
}
