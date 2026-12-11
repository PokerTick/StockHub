package com.example.mimeproductivity.ui.addtransaction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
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

    private companion object {
        const val KEY_INCOME = "income"
        const val KEY_DATE = "date"
    }
}
