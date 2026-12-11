package com.example.mimeproductivity.core.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val rupiahNumber = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"))

fun formatRupiah(amount: Long, showPlus: Boolean = false): String {
    val sign = when {
        amount < 0 -> "-"
        showPlus && amount > 0 -> "+"
        else -> ""
    }
    return "${sign}Rp ${rupiahNumber.format(abs(amount))}"
}

// Short form for narrow cards, following the design: thousands with a K suffix (Rp 2.450K).
fun formatRupiahShort(amount: Long): String {
    if (abs(amount) < THOUSAND) return formatRupiah(amount)
    val sign = if (amount < 0) "-" else ""
    return "${sign}Rp ${rupiahNumber.format(abs(amount) / THOUSAND)}K"
}

private const val THOUSAND = 1_000L
