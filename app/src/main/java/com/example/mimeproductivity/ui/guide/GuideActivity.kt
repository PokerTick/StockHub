package com.example.mimeproductivity.ui.guide

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityGuideBinding
import com.example.mimeproductivity.ui.article.ArticleReaderActivity
import com.example.mimeproductivity.ui.article.ArticleReaderViewModel
import com.example.mimeproductivity.ui.common.padForMainScreen
import com.example.mimeproductivity.ui.common.setUpHeader
import com.example.mimeproductivity.ui.common.setUpTabs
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
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.modules.collect(adapter::submitList)
            }
        }
        // TODO: categories, see all, notifications, profile.
    }
}
