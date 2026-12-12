package com.example.mimeproductivity.ui.finance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.DailySales
import com.example.mimeproductivity.model.FinanceSummary
import com.example.mimeproductivity.model.SalesTip
import com.example.mimeproductivity.model.Transaction
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class Period(val days: Int) { DAILY(1), WEEKLY(7), MONTHLY(30) }

class FinanceViewModel(private val state: SavedStateHandle) : ViewModel() {
    val period: StateFlow<Period> = state.getStateFlow(KEY_PERIOD, Period.WEEKLY)

    val transactions: StateFlow<List<Transaction>> = Repositories.finance.transactions

    val loadState = Repositories.finance.loadState

    val isOwner: Flow<Boolean> = Repositories.session.isOwner

    val summary: Flow<FinanceSummary> = combine(transactions, period) { all, selected ->
        FinanceSummary.of(all, selected.days, LocalDate.now())
    }

    // The chart always covers the last 7 days, whatever period the summary cards use.
    val dailySales: Flow<List<DailySales>> = transactions.map {
        DailySales.lastDays(it, CHART_DAYS, LocalDate.now())
    }

    fun retry() {
        viewModelScope.launch { Repositories.finance.refresh() }
    }

    private val pickedDay = state.getStateFlow<Long?>(KEY_DAY, null)

    // Falls back to the peak day until one is picked, or once the picked day leaves the chart.
    val selectedDay: Flow<Int> = combine(dailySales, pickedDay) { days, picked ->
        val index = days.indexOfFirst { it.date.toEpochDay() == picked }
        if (index >= 0) index else days.indices.maxByOrNull { days[it].amount } ?: 0
    }

    val tip: Flow<SalesTip> = dailySales.map(SalesTip::of)

    fun selectDay(date: LocalDate) {
        state[KEY_DAY] = date.toEpochDay()
    }

    fun select(period: Period) {
        state[KEY_PERIOD] = period
    }

    private companion object {
        const val KEY_PERIOD = "period"
        const val KEY_DAY = "day"
        const val CHART_DAYS = 7
    }
}
