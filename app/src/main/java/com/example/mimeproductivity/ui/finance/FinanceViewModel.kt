package com.example.mimeproductivity.ui.finance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.DummyFinanceData
import com.example.mimeproductivity.model.Transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Period { DAILY, WEEKLY, MONTHLY }

class FinanceViewModel(private val state: SavedStateHandle) : ViewModel() {
    // TODO: reload the figures when the period changes.
    val period: StateFlow<Period> = state.getStateFlow(KEY_PERIOD, Period.WEEKLY)

    private val _transactions = MutableStateFlow(DummyFinanceData.transactions)
    val transactions: StateFlow<List<Transaction>> = _transactions.asStateFlow()

    fun select(period: Period) {
        state[KEY_PERIOD] = period
    }

    private companion object {
        const val KEY_PERIOD = "period"
    }
}
