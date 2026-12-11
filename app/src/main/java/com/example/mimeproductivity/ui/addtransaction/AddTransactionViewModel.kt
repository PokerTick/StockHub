package com.example.mimeproductivity.ui.addtransaction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.FinanceRepository
import com.google.android.material.datepicker.MaterialDatePicker

class AddTransactionViewModel(private val state: SavedStateHandle) : ViewModel() {
    val isIncome = state.getStateFlow(KEY_INCOME, true)

    // UTC midnight, the format MaterialDatePicker reads and returns.
    val date = state.getStateFlow(KEY_DATE, MaterialDatePicker.todayInUtcMilliseconds())

    fun selectType(income: Boolean) {
        state[KEY_INCOME] = income
    }

    fun selectDate(utcMillis: Long) {
        state[KEY_DATE] = utcMillis
    }

    // TODO: send to POST /transactions once the backend contract is final; kept in memory for now.
    fun save(title: String, time: String, amount: Long, method: String) =
        FinanceRepository.add(title.trim(), time, amount, method, isIncome.value)

    private companion object {
        const val KEY_INCOME = "income"
        const val KEY_DATE = "date"
    }
}
