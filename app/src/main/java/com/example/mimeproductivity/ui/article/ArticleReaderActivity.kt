package com.example.mimeproductivity.ui.article

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityArticleReaderBinding
import com.example.mimeproductivity.databinding.ViewArticleSectionBinding
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.guide.showCategoryTag
import kotlinx.coroutines.launch

class ArticleReaderActivity : AppCompatActivity() {
    private lateinit var binding: ActivityArticleReaderBinding
    private val viewModel: ArticleReaderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityArticleReaderBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        binding.header.textSubtitle.setText(R.string.guide_title)
        binding.header.buttonBack.setOnClickListener { finish() }

        val module = viewModel.module
        val article = viewModel.article
        binding.textEmpty.isVisible = module == null || article == null
        binding.content.isVisible = !binding.textEmpty.isVisible
        if (module == null || article == null) return

        binding.textCategory.showCategoryTag(module.category)
        binding.textTitle.text = module.title
        binding.textInfo.text = module.info
        val inflater = LayoutInflater.from(this)
        article.sections.forEach { section ->
            ViewArticleSectionBinding.inflate(inflater, binding.listSections, true).apply {
                textHeading.text = section.heading
                textBody.text = section.body
            }
        }
        binding.buttonDone.setOnClickListener { viewModel.markDone() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.isDone.collect(::showDone)
            }
        }
    }

    private fun showDone(done: Boolean) {
        // Set on every emission: a recreated Activity (rotation) starts without the old result.
        if (done) setResult(RESULT_OK, Intent().putExtra(EXTRA_MODULE_ID, viewModel.module?.id))
        binding.buttonDone.isEnabled = !done
        binding.buttonDone.setText(if (done) R.string.article_done else R.string.article_mark_done)
        binding.buttonDone.setIconResource(if (done) R.drawable.ic_check_badge else R.drawable.ic_save)
    }

    companion object {
        const val EXTRA_MODULE_ID = "moduleId"
        const val EXTRA_DONE = "done"

        fun intent(context: Context, moduleId: String, done: Boolean) =
            Intent(context, ArticleReaderActivity::class.java)
                .putExtra(EXTRA_MODULE_ID, moduleId)
                .putExtra(EXTRA_DONE, done)
    }
}
