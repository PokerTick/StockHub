package com.example.mimeproductivity.ui.finance

import android.content.Context
import com.example.mimeproductivity.R
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

fun formatTransactionTime(context: Context, dateTime: LocalDateTime): String {
    val today = LocalDate.now()
    return when (dateTime.toLocalDate()) {
        today -> context.getString(R.string.transaction_time_today, dateTime.format(timeFormat))
        today.minusDays(1) -> context.getString(R.string.transaction_time_yesterday)
        else -> dateTime.format(dateFormat)
    }
}
