package com.example.mimeproductivity.ui.addtransaction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.FinanceRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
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
    // The picker gives a UTC-midnight day; keep that day and stamp it with the current local time.
    fun save(title: String, amount: Long, method: String) {
        val day = Instant.ofEpochMilli(date.value).atZone(ZoneOffset.UTC).toLocalDate()
        val dateTime = LocalDateTime.of(day, LocalTime.now())
        FinanceRepository.add(title.trim(), dateTime, amount, method, isIncome.value)
    }

    private companion object {
        const val KEY_INCOME = "income"
        const val KEY_DATE = "date"
    }
}
