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
