package com.example.mimeproductivity.ui.article

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.state.LoadState
import com.example.mimeproductivity.core.state.SaveState
import com.example.mimeproductivity.databinding.ActivityArticleReaderBinding
import com.example.mimeproductivity.databinding.ViewArticleSectionBinding
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.show
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.example.mimeproductivity.ui.guide.showCategoryTag
import kotlinx.coroutines.launch

class ArticleReaderActivity : AppCompatActivity() {
    private lateinit var binding: ActivityArticleReaderBinding
    private val viewModel: ArticleReaderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityArticleReaderBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        binding.header.textSubtitle.setText(R.string.guide_title)
        binding.header.buttonBack.setOnClickListener { finish() }

        binding.buttonDone.setOnClickListener { viewModel.markDone() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect(::show) }
                viewModel.saving.state.collect { state ->
                    if (state == SaveState.FAILED) {
                        binding.root.showSaveFailed { viewModel.markDone() }
                        viewModel.saving.reset()
                    }
                }
            }
        }
    }

    private var sectionsShown = false

    private fun show(state: ArticleState) {
        binding.load.show(state.load, binding.content, viewModel::retry)
        if (state.load != LoadState.READY) {
            binding.textEmpty.isVisible = false
            return
        }
        val module = state.module
        val article = state.article
        binding.textEmpty.isVisible = module == null || article == null
        binding.content.isVisible = !binding.textEmpty.isVisible
        if (module == null || article == null) return

        binding.textCategory.showCategoryTag(module.category)
        binding.textTitle.text = module.title
        binding.textInfo.text = module.info
        if (!sectionsShown) {
            sectionsShown = true
            article.sections.forEach { section ->
                ViewArticleSectionBinding.inflate(layoutInflater, binding.listSections, true).apply {
                    textHeading.text = section.heading
                    textBody.text = section.body
                }
            }
        }
        showDone(module.progress == GuideModule.COMPLETE)
    }

    private fun showDone(done: Boolean) {
        binding.buttonDone.isEnabled = !done
        binding.buttonDone.setText(if (done) R.string.article_done else R.string.article_mark_done)
        binding.buttonDone.setIconResource(if (done) R.drawable.ic_check_badge else R.drawable.ic_save)
    }

    companion object {
        const val EXTRA_MODULE_ID = "moduleId"

        fun intent(context: Context, moduleId: String) =
            Intent(context, ArticleReaderActivity::class.java).putExtra(EXTRA_MODULE_ID, moduleId)
    }
}
