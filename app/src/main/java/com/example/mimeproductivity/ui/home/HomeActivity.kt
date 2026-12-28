package com.example.mimeproductivity.ui.home

import android.content.Intent
import android.os.Bundle
import android.text.SpannableString
import android.text.style.RelativeSizeSpan
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.util.formatRupiah
import com.example.mimeproductivity.databinding.ActivityHomeBinding
import com.example.mimeproductivity.databinding.ViewProductRowBinding
import com.example.mimeproductivity.model.FinanceSummary
import com.example.mimeproductivity.model.GuideProgress
import com.example.mimeproductivity.model.TopProduct
import com.example.mimeproductivity.ui.addtransaction.AddTransactionActivity
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.markUnavailable
import com.example.mimeproductivity.ui.common.openTab
import com.example.mimeproductivity.ui.common.padForMainScreen
import com.example.mimeproductivity.ui.common.setUpHeader
import com.example.mimeproductivity.ui.common.setUpTabs
import com.example.mimeproductivity.ui.common.show
import com.example.mimeproductivity.ui.finance.formatTransactionTime
import com.example.mimeproductivity.ui.steps.GuideStepsActivity
import java.time.LocalTime
import kotlin.math.abs
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private val viewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForMainScreen(binding.nav.root)
        setUpTabs(binding.nav, R.id.nav_home)
        setUpHeader(binding.header)
        binding.setup.shortcutStock.setOnClickListener { openTab(R.id.nav_stock) }
        binding.setup.shortcutFinance.setOnClickListener { openTab(R.id.nav_finance) }
        binding.setup.shortcutGuide.setOnClickListener { openTab(R.id.nav_guide) }
        binding.setup.buttonContinue.setOnClickListener {
            startActivity(Intent(this, GuideStepsActivity::class.java))
        }

        binding.status.switchOpen.setOnCheckedChangeListener { button, isOpen ->
            button.setText(if (isOpen) R.string.home_open else R.string.home_closed)
        }
        binding.buttonToggleBalance.setOnClickListener { viewModel.toggleBalance() }
        observeBalance()
        binding.setup.shortcutPos.setOnClickListener {
            startActivity(Intent(this, AddTransactionActivity::class.java))
        }
        // The stock list opens sorted by best seller.
        binding.products.buttonSeeAll.setOnClickListener { openTab(R.id.nav_stock) }
        binding.promo.buttonShare.setOnClickListener { shareCatalog() }
        // TODO: withdraw, order check, online catalog and QR.
        listOf(
            binding.balance.buttonWithdraw, binding.status.buttonCheck, binding.promo.buttonCatalog,
            binding.promo.buttonQr,
        ).forEach { it.markUnavailable() }
    }

    private fun shareCatalog() {
        val products = viewModel.catalogProducts()
        if (products.isEmpty()) {
            Toast.makeText(this, R.string.catalog_empty, Toast.LENGTH_SHORT).show()
            return
        }
        val lines = products.joinToString("\n") {
            getString(R.string.catalog_line, it.name, formatRupiah(it.price))
        }
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, getString(R.string.catalog_message, viewModel.storeName, lines))
        startActivity(Intent.createChooser(send, getString(R.string.action_share)))
    }

    // Set on every start so the greeting stays right when the app is reopened later.
    override fun onStart() {
        super.onStart()
        binding.textGreeting.setText(
            when (LocalTime.now().hour) {
                in 4..10 -> R.string.home_greeting_morning
                in 11..14 -> R.string.home_greeting_noon
                in 15..17 -> R.string.home_greeting_afternoon
                else -> R.string.home_greeting_evening
            }
        )
    }

    private fun showGuideProgress(progress: GuideProgress) = with(binding.setup) {
        textSetupPercent.text = getString(R.string.home_setup_progress, progress.percent)
        progressSetup.progress = progress.percent
        progressSetup.contentDescription = textSetupPercent.text
        textNextStep.text = progress.nextStep?.let {
            getString(R.string.home_next_step_text, it.title)
        } ?: getString(R.string.home_next_step_done)
    }

    private fun observeBalance() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.guideProgress.collect(::showGuideProgress) }
                launch { viewModel.loadState.collect { binding.load.show(it, binding.scrollContent, viewModel::retry) } }
                launch { viewModel.topProducts.collect(::showTopProducts) }
                launch { viewModel.businessName.collect { binding.textStoreName.text = it } }
                launch {
                    viewModel.updatedAt.collect {
                        binding.balance.textUpdated.isVisible = it != null
                        if (it == null) return@collect
                        binding.balance.textUpdated.text = getString(
                            R.string.home_updated_at,
                            formatTransactionTime(this@HomeActivity, it),
                        )
                    }
                }
                // The balance is profit, which staff accounts must not see (PRD Feature J).
                launch {
                    viewModel.isOwner.collect {
                        binding.balance.root.isVisible = it
                        binding.buttonToggleBalance.isVisible = it
                    }
                }
                combine(viewModel.balance, viewModel.balanceVisible, ::Pair)
                    .collect { (balance, visible) -> showBalance(balance, visible) }
            }
        }
    }

    private fun showTopProducts(products: List<TopProduct>) = with(binding.products) {
        listOf(productFirst, productSecond).forEachIndexed { index, row ->
            val product = products.getOrNull(index)
            row.root.isVisible = product != null
            if (product != null) row.show(product)
        }
        textNoProducts.isVisible = products.isEmpty()
    }

    private fun showBalance(summary: FinanceSummary, visible: Boolean) {
        val balance =
            if (visible) formatRupiah(summary.net) else getString(R.string.home_balance_hidden)
        val change = FinanceSummary.change(summary.net, summary.previousNet)
        binding.balance.textGrowth.isVisible = visible && change != null
        if (change != null) {
            binding.balance.textGrowth.text = getString(
                R.string.home_balance_growth, if (change >= 0) "+" else "-", abs(change)
            )
        }
        binding.balance.textBalance.text = SpannableString(balance).apply {
            setSpan(RelativeSizeSpan(CURRENCY_SCALE), 0, balance.indexOf(' '), 0)
        }
        binding.buttonToggleBalance.setImageResource(
            if (visible) R.drawable.ic_eye else R.drawable.ic_eye_off
        )
        binding.buttonToggleBalance.contentDescription = getString(
            if (visible) R.string.action_hide_balance else R.string.action_show_balance
        )
    }

    private fun ViewProductRowBinding.show(product: TopProduct) {
        textName.text = product.name
        textSold.text = getString(R.string.home_product_sold, product.sold, product.soldUnit)
        textTotal.text = formatRupiah(product.total)
    }

    private companion object {
        const val CURRENCY_SCALE = 0.65f
    }
}
