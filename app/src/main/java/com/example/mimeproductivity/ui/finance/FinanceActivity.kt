package com.example.mimeproductivity.ui.finance

import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.util.TransactionCsv
import com.example.mimeproductivity.core.util.formatRupiahShort
import com.example.mimeproductivity.databinding.ActivityFinanceBinding
import com.example.mimeproductivity.model.DailySales
import com.example.mimeproductivity.model.FinanceSummary
import com.example.mimeproductivity.model.SalesTip
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.padForMainScreen
import com.example.mimeproductivity.ui.common.setUpHeader
import com.example.mimeproductivity.ui.common.setUpTabs
import com.example.mimeproductivity.ui.common.show
import java.io.IOException
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FinanceActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFinanceBinding
    private val viewModel: FinanceViewModel by viewModels()
    private val adapter = TransactionAdapter()
    private var shownDays: List<DailySales> = emptyList()

    // The system file picker lets the user choose where to save, so no storage permission is needed.
    private val saveReport =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri != null) writeReport(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityFinanceBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForMainScreen(binding.nav.root)
        setUpTabs(binding.nav, R.id.nav_finance)
        setUpHeader(binding.header)

        binding.listTransactions.adapter = adapter
        binding.buttonAll.setOnClickListener {
            startActivity(Intent(this, TransactionsActivity::class.java))
        }
        binding.chartSales.onDayPicked = { index ->
            shownDays.getOrNull(index)?.let { viewModel.selectDay(it.date) }
        }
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
        binding.buttonDownload.setOnClickListener {
            saveReport.launch(getString(R.string.finance_report_name, LocalDate.now().toString()))
        }
    }

    private fun writeReport(uri: Uri) {
        val csv = TransactionCsv.build(viewModel.transactions.value)
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                try {
                    contentResolver.openOutputStream(uri, "wt")?.use { it.write(csv.toByteArray()) } != null
                } catch (e: IOException) {
                    false
                }
            }
            val message = if (saved) R.string.finance_report_saved else R.string.finance_report_failed
            Toast.makeText(this@FinanceActivity, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showTip(tip: SalesTip) {
        val percent = (tip as? SalesTip.BusyDay)?.let { "${it.percentAboveAverage}%" }
        val text = when (tip) {
            SalesTip.NoSales -> getString(R.string.finance_tips_none)
            SalesTip.Steady -> getString(R.string.finance_tips_steady)
            is SalesTip.BusyDay -> getString(
                R.string.finance_tips_busy,
                tip.day.getDisplayName(TextStyle.FULL, INDONESIAN),
                percent,
            )
        }
        binding.textTips.text = SpannableString(text).apply {
            if (percent == null) return@apply
            val start = text.indexOf(percent)
            val end = start + percent.length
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

    private fun showChart(days: List<DailySales>, selected: Int) {
        shownDays = days
        binding.chartSales.show(days.map { it.amount }, selected)
        val today = LocalDate.now()
        binding.rowDays.children.forEachIndexed { index, label ->
            val day = days.getOrNull(index) ?: return@forEachIndexed
            (label as TextView).text = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, INDONESIAN)
            label.setTextColor(
                getColor(if (day.date == today) R.color.primary else R.color.on_surface_variant)
            )
        }
        val day = days.getOrNull(selected)
        val hasSales = days.any { it.amount > 0 }
        binding.textPeak.isVisible = hasSales
        binding.textChartEmpty.isVisible = !hasSales
        binding.chartSales.contentDescription = if (day != null && hasSales) {
            val amount = formatRupiahShort(day.amount)
            binding.textPeak.text = getString(
                R.string.finance_chart_peak,
                amount,
                day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, INDONESIAN),
            )
            getString(
                R.string.finance_chart_description,
                amount,
                day.date.dayOfWeek.getDisplayName(TextStyle.FULL, INDONESIAN),
            )
        } else {
            getString(R.string.finance_chart_empty)
        }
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
                launch { viewModel.loadState.collect { binding.load.show(it, binding.scrollContent, viewModel::retry) } }
                launch {
                    viewModel.transactions.collect {
                        adapter.submitList(it)
                        binding.textNoTransactions.isVisible = it.isEmpty()
                    }
                }
                launch {
                    combine(viewModel.dailySales, viewModel.selectedDay, ::Pair)
                        .collect { (days, selected) -> showChart(days, selected) }
                }
                launch { viewModel.tip.collect(::showTip) }
                // Totals and the sales trend reveal profit; staff keep only the transaction list.
                launch {
                    viewModel.isOwner.collect {
                        binding.groupPeriod.isVisible = it
                        binding.rowSummary.isVisible = it
                        binding.cardChart.isVisible = it
                        binding.cardTips.isVisible = it
                        binding.buttonDownload.isVisible = it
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

private val INDONESIAN: Locale = Locale.forLanguageTag("id")
