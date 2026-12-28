package com.example.mimeproductivity.ui.stock

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.speech.RecognizerIntent
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.state.SaveState
import com.example.mimeproductivity.core.util.StockCsv
import com.example.mimeproductivity.databinding.ActivityStockBinding
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.ui.addstock.AddStockActivity
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.markUnavailable
import com.example.mimeproductivity.ui.common.openAddStock
import com.example.mimeproductivity.ui.common.padForMainScreen
import com.example.mimeproductivity.ui.common.scanBarcode
import com.example.mimeproductivity.ui.common.setUpHeader
import com.example.mimeproductivity.ui.common.setUpTabs
import com.example.mimeproductivity.ui.common.show
import com.example.mimeproductivity.ui.common.showScanFailed
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.example.mimeproductivity.ui.common.showUnavailable
import com.example.mimeproductivity.ui.common.writeCsv
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.LocalDate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class StockActivity : AppCompatActivity() {
    private lateinit var binding: ActivityStockBinding
    private val viewModel: StockViewModel by viewModels()
    private val adapter = ProductAdapter(
        onOpen = { openDetail(it.product.id) },
        onMore = ::showProductMenu,
    )

    // The phone's speech app records and returns text, so no microphone permission is needed.
    private val voiceSearch =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            spoken?.firstOrNull()?.let { binding.inputSearch.setText(it) }
        }

    private fun startVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.stock_voice_prompt))
        try {
            voiceSearch.launch(intent)
        } catch (e: ActivityNotFoundException) {
            binding.inputSearch.showUnavailable()
        }
    }

    // The system file picker lets the user choose where to save, so no storage permission is needed.
    private val saveExport =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri == null) return@registerForActivityResult
            val csv = StockCsv.build(viewModel.exportProducts())
            lifecycleScope.launch {
                val message = if (writeCsv(uri, csv)) R.string.stock_exported
                else R.string.finance_report_failed
                Toast.makeText(this@StockActivity, message, Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityStockBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForMainScreen(binding.nav.root)
        setUpTabs(binding.nav, R.id.nav_stock)
        setUpHeader(binding.header)

        binding.listProducts.adapter = adapter
        binding.buttonBack.setOnClickListener { finish() }
        binding.buttonAddProduct.setOnClickListener { openAddStock() }
        binding.buttonSort.setOnClickListener(::showSortMenu)
        binding.buttonScan.setOnClickListener {
            val model = viewModel
            scanBarcode(model::onScanned) { binding.root.showScanFailed() }
        }
        binding.buttonExport.setOnClickListener {
            saveExport.launch(getString(R.string.stock_export_name, LocalDate.now().toString()))
        }
        // The long hint is cut off once the system font is enlarged.
        if (resources.configuration.fontScale > 1f) binding.inputSearch.setHint(R.string.stock_search_hint_short)
        // Decorative icon: a null listener keeps TalkBack from stopping on it.
        binding.layoutSearch.setStartIconOnClickListener(null)
        binding.layoutSearch.setEndIconOnClickListener { startVoiceSearch() }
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

    private fun openScanned(code: String) {
        val product = viewModel.findByBarcode(code)
        if (product != null) {
            openDetail(product.id)
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.scan_unknown_title)
            .setMessage(getString(R.string.scan_unknown_message, code))
            .setNegativeButton(R.string.stock_delete_cancel, null)
            .setPositiveButton(R.string.scan_unknown_add) { _, _ ->
                startActivity(
                    Intent(this, AddStockActivity::class.java)
                        .putExtra(AddStockActivity.EXTRA_BARCODE, code)
                )
            }
            .show()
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

    private val StockSort.label
        get() = when (this) {
            StockSort.POPULAR -> R.string.stock_sort_popular
            StockSort.NAME -> R.string.stock_sort_name
            StockSort.STOCK_LOW -> R.string.stock_sort_stock
            StockSort.PRICE_HIGH -> R.string.stock_sort_price
        }

    private fun showSortMenu(anchor: View) {
        val menu = PopupMenu(this, anchor)
        StockSort.entries.forEach { menu.menu.add(0, it.ordinal, it.ordinal, it.label) }
        menu.setOnMenuItemClickListener {
            viewModel.sortBy(StockSort.entries[it.itemId])
            true
        }
        menu.show()
    }

    private fun showProductMenu(anchor: View, item: StockItem) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add(0, MENU_EDIT, 0, R.string.stock_menu_edit)
        menu.menu.add(0, MENU_DELETE, 1, R.string.stock_menu_delete)
        menu.setOnMenuItemClickListener {
            if (it.itemId == MENU_EDIT) {
                startActivity(AddStockActivity.editIntent(this, item.product.id))
            } else {
                confirmDelete(item.product)
            }
            true
        }
        menu.show()
    }

    private fun confirmDelete(product: Product) {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.stock_delete_title, product.name))
            .setMessage(R.string.stock_delete_message)
            .setNegativeButton(R.string.stock_delete_cancel, null)
            .setPositiveButton(R.string.stock_delete_confirm) { _, _ ->
                viewModel.delete(product.id)
            }
            .show()
    }

    private fun showDeleteState(state: SaveState) {
        if (state == SaveState.SAVED) {
            Toast.makeText(this, R.string.stock_deleted, Toast.LENGTH_SHORT).show()
            viewModel.deleting.reset()
        } else if (state == SaveState.FAILED) {
            binding.root.showSaveFailed(binding.nav.root, viewModel.deleting.errorMessage, viewModel::retryDelete)
            viewModel.deleting.reset()
        }
    }

    private fun observeProducts() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.summary.collect(::showSummaries) }
                launch {
                    viewModel.scanned.filterNotNull().collect {
                        viewModel.onScanned(null)
                        openScanned(it)
                    }
                }
                launch {
                    viewModel.businessName.collect {
                        binding.textStore.text = getString(R.string.stock_subtitle, it)
                    }
                }
                launch { viewModel.deleting.state.collect(::showDeleteState) }
                launch { viewModel.isOwner.collect { binding.buttonExport.isVisible = it } }
                launch { viewModel.loadState.collect { binding.load.show(it, binding.scrollContent, viewModel::retry) } }
                viewModel.uiState.collect { state ->
                    adapter.submitList(state.items)
                    binding.textEmpty.isVisible = state.items.isEmpty()
                    binding.textEmpty.setText(
                        if (state.hasProducts) R.string.stock_empty else R.string.stock_none
                    )
                    showListTitle(state.items.size)
                    showFilterActive(state.filterActive)
                    binding.buttonSort.text =
                        getString(R.string.stock_sort, getString(state.sort.label))
                }
            }
        }
    }

    private companion object {
        const val MENU_EDIT = 1
        const val MENU_DELETE = 2
        const val COUNT_SCALE = 0.8f
        const val SUMMARY_SCALE = 1.7f
    }
}
