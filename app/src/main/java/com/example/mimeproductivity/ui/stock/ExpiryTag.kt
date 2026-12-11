package com.example.mimeproductivity.ui.stock

import android.widget.TextView
import androidx.core.view.isVisible
import com.example.mimeproductivity.R
import com.example.mimeproductivity.model.ExpiryLevel
import com.example.mimeproductivity.model.ProductBatch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val shortDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

fun formatExpiryDate(date: LocalDate): String = shortDate.format(date)

fun TextView.showExpiryTag(batch: ProductBatch?, today: LocalDate = LocalDate.now()) {
    val level = batch?.expiryLevel(today)
    isVisible = level != null
    if (batch == null || level == null) return
    val days = batch.daysLeft(today) ?: return
    text = when {
        days < 0 -> context.getString(R.string.expiry_expired)
        days == 0L -> context.getString(R.string.expiry_today)
        level == ExpiryLevel.SAFE -> context.getString(R.string.expiry_date, formatExpiryDate(batch.expiry!!))
        else -> resources.getQuantityString(R.plurals.expiry_days, days.toInt(), days.toInt())
    }
    val (background, color) = when (level) {
        ExpiryLevel.DANGER -> R.drawable.bg_badge_low to R.color.error
        ExpiryLevel.WARNING -> R.drawable.bg_badge_warning to R.color.on_warning_container
        ExpiryLevel.SAFE -> R.drawable.bg_badge_ok to R.color.secondary
    }
    setBackgroundResource(background)
    setTextColor(context.getColor(color))
}
