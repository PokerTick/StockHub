package com.example.mimeproductivity.ui.finance

import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.util.formatRupiahShort
import com.example.mimeproductivity.databinding.ActivityFinanceBinding
import com.example.mimeproductivity.model.FinanceSummary
import com.example.mimeproductivity.ui.common.padForMainScreen
import com.example.mimeproductivity.ui.common.setUpHeader
import com.example.mimeproductivity.ui.common.setUpTabs
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class FinanceActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFinanceBinding
    private val viewModel: FinanceViewModel by viewModels()
    private val adapter = TransactionAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityFinanceBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForMainScreen(binding.nav.root)
        setUpTabs(binding.nav, R.id.nav_finance)
        setUpHeader(binding.header)

        binding.listTransactions.adapter = adapter
        highlightTips()
        binding.buttonBack.setOnClickListener { finish() }
        binding.groupPeriod.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            viewModel.select(
                when (checkedId) {
                    R.id.period_daily -> Period.DAILY
                    R.id.period_monthly -> Period.MONTHLY
                    else -> Period.WEEKLY
                }
            )
        }
        observeState()
        // TODO: download, all transactions, notifications, profile.
    }

    private fun highlightTips() {
        val text = getString(R.string.finance_tips)
        val highlight = getString(R.string.finance_tips_highlight)
        val start = text.indexOf(highlight)
        if (start < 0) return
        val end = start + highlight.length
        binding.textTips.text = SpannableString(text).apply {
            setSpan(ForegroundColorSpan(getColor(R.color.primary)), start, end, 0)
            setSpan(StyleSpan(Typeface.BOLD), start, end, 0)
        }
    }

    private fun showSummary(summary: FinanceSummary, period: Period) {
        val comparison = getString(
            when (period) {
                Period.DAILY -> R.string.finance_vs_daily
                Period.WEEKLY -> R.string.finance_vs_weekly
                Period.MONTHLY -> R.string.finance_vs_monthly
            }
        )
        binding.textIncome.text = formatRupiahShort(summary.income)
        binding.textExpense.text = formatRupiahShort(summary.expense)
        binding.textIncomeTrend.showTrend(
            FinanceSummary.change(summary.income, summary.previousIncome), goodWhenUp = true, comparison
        )
        binding.textExpenseTrend.showTrend(
            FinanceSummary.change(summary.expense, summary.previousExpense), goodWhenUp = false, comparison
        )
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.period.collect {
                        binding.groupPeriod.check(
                            when (it) {
                                Period.DAILY -> R.id.period_daily
                                Period.WEEKLY -> R.id.period_weekly
                                Period.MONTHLY -> R.id.period_monthly
                            }
                        )
                    }
                }
                launch { viewModel.transactions.collect(adapter::submitList) }
                // Totals and the sales trend reveal profit; staff keep only the transaction list.
                launch {
                    viewModel.isOwner.collect {
                        binding.groupPeriod.isVisible = it
                        binding.rowSummary.isVisible = it
                        binding.cardChart.isVisible = it
                    }
                }
                launch {
                    combine(viewModel.summary, viewModel.period, ::Pair)
                        .collect { (summary, period) -> showSummary(summary, period) }
                }
            }
        }
    }
}
