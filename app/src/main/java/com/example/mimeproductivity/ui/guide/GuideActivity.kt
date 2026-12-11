package com.example.mimeproductivity.ui.guide

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityGuideBinding
import com.example.mimeproductivity.model.GuideCategory
import com.example.mimeproductivity.ui.article.ArticleReaderActivity
import com.example.mimeproductivity.ui.article.ArticleReaderViewModel
import com.example.mimeproductivity.ui.common.padForMainScreen
import com.example.mimeproductivity.ui.common.setUpHeader
import com.example.mimeproductivity.ui.common.setUpTabs
import com.example.mimeproductivity.ui.steps.GuideStepsActivity
import kotlinx.coroutines.launch

class GuideActivity : AppCompatActivity() {
    private lateinit var binding: ActivityGuideBinding
    private val viewModel: GuideViewModel by viewModels()
    private val adapter = GuideModuleAdapter { module ->
        openArticle.launch(ArticleReaderActivity.intent(
                this, module.id, module.progress >= ArticleReaderViewModel.COMPLETE
            ))
    }

    // Registered before onCreate finishes, as the Activity Result API requires.
    private val openArticle =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            result.data?.getStringExtra(ArticleReaderActivity.EXTRA_MODULE_ID)
                ?.takeIf { result.resultCode == RESULT_OK }
                ?.let(viewModel::markDone)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityGuideBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForMainScreen(binding.nav.root)
        setUpTabs(binding.nav, R.id.nav_guide)
        setUpHeader(binding.header)

        binding.listModules.adapter = adapter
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
        // TODO: see all, notifications.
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

    private fun showCategories(selected: GuideCategory?) {
        categoryCards.forEach { (card, category) -> card.show(category, category == selected) }
        binding.textFilter.isVisible = selected != null
        if (selected != null) {
            binding.textFilter.text =
                getString(R.string.guide_filter_active, getString(selected.nameRes()))
        }
    }
}
