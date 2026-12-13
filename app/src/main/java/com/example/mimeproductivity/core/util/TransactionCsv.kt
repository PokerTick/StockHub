package com.example.mimeproductivity.core.util

import com.example.mimeproductivity.model.Transaction
import java.time.format.DateTimeFormatter

object TransactionCsv {
    private val DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun build(transactions: List<Transaction>): String = Csv.build(
        listOf("Tanggal", "Jenis", "Keterangan", "Kategori", "Metode", "Nominal", "Catatan"),
        transactions.map {
            listOf(
                it.dateTime.format(DATE),
                if (it.isIncome) "Pemasukan" else "Pengeluaran",
                Csv.text(it.title),
                Csv.text(it.category),
                Csv.text(it.method),
                it.signedAmount.toString(),
                Csv.text(it.note),
            )
        },
    )
}
