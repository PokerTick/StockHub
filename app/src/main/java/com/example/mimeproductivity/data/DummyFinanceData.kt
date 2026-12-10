package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Transaction
import com.example.mimeproductivity.model.TransactionType

// TODO: replace with API data.
object DummyFinanceData {
    val transactions = listOf(
        Transaction("Penjualan Dimsum", "Hari ini, 14:20", "+Rp 45.000", "QRIS StockHub", TransactionType.SALE),
        Transaction("Belanja Minyak Goreng", "Hari ini, 10:15", "-Rp 170.000", "Tunai", TransactionType.PURCHASE),
        Transaction("Penjualan Katering", "Kemarin", "+Rp 375.000", "Transfer Bank", TransactionType.CATERING),
    )
}
