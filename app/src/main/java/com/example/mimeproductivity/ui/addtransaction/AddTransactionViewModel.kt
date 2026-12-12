package com.example.mimeproductivity.ui.addtransaction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.data.Repositories
import com.google.android.material.datepicker.MaterialDatePicker
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

class AddTransactionViewModel(private val state: SavedStateHandle) : ViewModel() {
    val isIncome = state.getStateFlow(KEY_INCOME, true)

    // UTC midnight, the format MaterialDatePicker reads and returns.
    val date = state.getStateFlow(KEY_DATE, MaterialDatePicker.todayInUtcMilliseconds())

    val saving = SaveAction(viewModelScope)

    fun selectType(income: Boolean) {
        state[KEY_INCOME] = income
    }

    fun selectDate(utcMillis: Long) {
        state[KEY_DATE] = utcMillis
    }

    // The picker gives a UTC-midnight day; keep that day and stamp it with the current local time.
    fun save(title: String, amount: Long, method: String, category: String, note: String) {
        val day = Instant.ofEpochMilli(date.value).atZone(ZoneOffset.UTC).toLocalDate()
        val dateTime = LocalDateTime.of(day, LocalTime.now())
        val income = isIncome.value
        saving.run {
            Repositories.finance.add(title.trim(), dateTime, amount, method, income, category, note.trim())
        }
    }

    private companion object {
        const val KEY_INCOME = "income"
        const val KEY_DATE = "date"
    }
}
