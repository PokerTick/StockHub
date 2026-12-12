package com.example.mimeproductivity.core.util

import com.example.mimeproductivity.model.Transaction
import java.time.format.DateTimeFormatter

// Semicolons and a byte order mark let spreadsheet apps with Indonesian settings open the file as is.
object TransactionCsv {
    private const val SEPARATOR = ";"
    private val DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val FORMULA_STARTS = setOf('=', '+', '-', '@', '\t', '\r')

    fun build(transactions: List<Transaction>): String = buildString {
        append('\uFEFF')
        appendRow("Tanggal", "Jenis", "Keterangan", "Kategori", "Metode", "Nominal", "Catatan")
        transactions.forEach {
            appendRow(
                it.dateTime.format(DATE),
                if (it.isIncome) "Pemasukan" else "Pengeluaran",
                text(it.title),
                text(it.category),
                text(it.method),
                it.signedAmount.toString(),
                text(it.note),
            )
        }
    }

    private fun StringBuilder.appendRow(vararg cells: String) {
        append(cells.joinToString(SEPARATOR)).append("\r\n")
    }

    // Typed text must not run as a spreadsheet formula, and may contain separators or new lines.
    private fun text(value: String): String {
        val safe = if (value.firstOrNull() in FORMULA_STARTS) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
