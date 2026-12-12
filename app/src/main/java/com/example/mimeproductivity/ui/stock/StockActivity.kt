package com.example.mimeproductivity.ui.stock

import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityStockBinding
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.ui.common.openAddStock
import com.example.mimeproductivity.ui.common.padForMainScreen
import com.example.mimeproductivity.ui.common.setUpHeader
import com.example.mimeproductivity.ui.common.setUpTabs
import com.example.mimeproductivity.ui.common.show
import kotlinx.coroutines.launch

class StockActivity : AppCompatActivity() {
    private lateinit var binding: ActivityStockBinding
    private val viewModel: StockViewModel by viewModels()
    private val adapter = ProductAdapter { item -> openDetail(item.product.id) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityStockBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForMainScreen(binding.nav.root)
        setUpTabs(binding.nav, R.id.nav_stock)
        setUpHeader(binding.header)

        binding.listProducts.adapter = adapter
        binding.buttonBack.setOnClickListener { finish() }
        binding.buttonAddProduct.setOnClickListener { openAddStock() }
        binding.buttonFilter.setOnClickListener { openFilter() }
        binding.inputSearch.doAfterTextChanged { viewModel.search(it.toString()) }
        binding.chipsCategory.setOnCheckedStateChangeListener { _, checkedIds ->
            viewModel.select(
                when (checkedIds.firstOrNull()) {
                    R.id.chip_grocery -> Category.GROCERY
                    R.id.chip_food -> Category.FOOD
                    R.id.chip_drink -> Category.DRINK
                    else -> null
                }
            )
        }
        observeProducts()
        // TODO: barcode scan, voice search, sort, item menu.
    }

    private fun showTotalBadge(total: Int) {
        val label = getString(R.string.stock_chip_all)
        val count = total.toString()
        binding.chipAll.text = SpannableString("$label  $count").apply {
            // Translucent white stays readable on the selected chip; grey on the others.
            val span = PillSpan(getColor(R.color.surface_container), getColor(R.color.on_surface))
            setSpan(span, length - count.length, length, 0)
        }
    }

    // One TextView so a long unit wraps under the number at large font sizes.
    private fun showSummary(view: TextView, number: Int, unit: Int, numberColor: Int) {
        val value = number.toString()
        view.text = SpannableString("$value ${getString(unit)}").apply {
            setSpan(RelativeSizeSpan(SUMMARY_SCALE), 0, value.length, 0)
            setSpan(StyleSpan(Typeface.BOLD), 0, value.length, 0)
            setSpan(ForegroundColorSpan(getColor(numberColor)), 0, value.length, 0)
        }
    }

    private fun showListTitle(count: Int) {
        val title = getString(R.string.stock_list_title, count)
        val start = title.indexOf('(')
        binding.textListTitle.text = SpannableString(title).apply {
            setSpan(RelativeSizeSpan(COUNT_SCALE), start, length, 0)
            setSpan(ForegroundColorSpan(getColor(R.color.on_surface_variant)), start, length, 0)
            setSpan(StyleSpan(Typeface.NORMAL), start, length, 0)
        }
    }

    private fun showSummaries(summary: StockSummary) {
        showTotalBadge(summary.total)
        showSummary(
            binding.textTotalValue, summary.total, R.string.stock_total_unit,
            R.color.on_surface
        )
        showSummary(
            binding.textLowValue, summary.lowStock, R.string.stock_low_unit,
            R.color.error
        )
    }

    private fun openDetail(productId: String) {
        if (supportFragmentManager.findFragmentByTag(ProductDetailSheet.TAG) != null) return
        ProductDetailSheet.newInstance(productId)
            .show(supportFragmentManager, ProductDetailSheet.TAG)
    }

    private fun openFilter() {
        if (supportFragmentManager.findFragmentByTag(StockFilterSheet.TAG) != null) return
        StockFilterSheet().show(supportFragmentManager, StockFilterSheet.TAG)
    }

    private fun showFilterActive(active: Boolean) {
        binding.buttonFilter.foreground =
            if (active) AppCompatResources.getDrawable(this, R.drawable.fg_notification_dot) else null
        binding.buttonFilter.contentDescription =
            getString(if (active) R.string.action_filter_active else R.string.action_filter)
    }

    private fun observeProducts() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.summary.collect(::showSummaries) }
                launch { viewModel.loadState.collect { binding.load.show(it, binding.scrollContent, viewModel::retry) } }
                viewModel.uiState.collect { state ->
                    adapter.submitList(state.items)
                    binding.textEmpty.isVisible = state.items.isEmpty()
                    showListTitle(state.items.size)
                    showFilterActive(state.filterActive)
                }
            }
        }
    }

    private companion object {
        const val COUNT_SCALE = 0.8f
        const val SUMMARY_SCALE = 1.7f
    }
}
