package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Transaction
import com.example.mimeproductivity.model.TransactionType

// TODO: replace with API data.
object DummyFinanceData {
    val transactions = listOf(
        Transaction("t1", "Penjualan Dimsum", "Hari ini, 14:20", 45_000, "QRIS StockHub", TransactionType.SALE),
        Transaction("t2", "Belanja Minyak Goreng", "Hari ini, 10:15", 170_000, "Tunai", TransactionType.PURCHASE),
        Transaction("t3", "Penjualan Katering", "Kemarin", 375_000, "Transfer Bank", TransactionType.CATERING),
    )
}
