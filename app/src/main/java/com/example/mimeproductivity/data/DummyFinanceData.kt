package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Transaction
import com.example.mimeproductivity.model.TransactionType
import com.example.mimeproductivity.model.TransactionType.CATERING
import com.example.mimeproductivity.model.TransactionType.PURCHASE
import com.example.mimeproductivity.model.TransactionType.SALE
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// TODO: replace with API data.
// Dates are relative to today so every period (daily, weekly, monthly) has figures in the demo.
object DummyFinanceData {
    fun transactions(today: LocalDate = LocalDate.now()): List<Transaction> {
        fun at(daysAgo: Long, hour: Int, minute: Int) =
            LocalDateTime.of(today.minusDays(daysAgo), LocalTime.of(hour, minute))
        fun tx(id: String, title: String, daysAgo: Long, hour: Int, minute: Int, amount: Long,
               method: String, type: TransactionType) =
            Transaction(id, title, at(daysAgo, hour, minute), amount, method, type)
        return listOf(
            tx("t1", "Penjualan Dimsum", 0, 14, 20, 45_000, "QRIS StockHub", SALE),
            tx("t2", "Belanja Minyak Goreng", 0, 10, 15, 170_000, "Tunai", PURCHASE),
            tx("t3", "Penjualan Katering", 1, 16, 0, 375_000, "Transfer Bank", CATERING),
            tx("t4", "Penjualan Harian", 1, 20, 30, 210_000, "Tunai", SALE),
            tx("t5", "Penjualan Harian", 3, 20, 10, 320_000, "Tunai", SALE),
            tx("t6", "Belanja Beras", 4, 9, 0, 300_000, "Tunai", PURCHASE),
            tx("t7", "Penjualan Katering", 5, 15, 45, 520_000, "Transfer Bank", CATERING),
            tx("t8", "Penjualan Harian", 9, 20, 0, 280_000, "QRIS StockHub", SALE),
            tx("t9", "Belanja Gas dan Kemasan", 11, 8, 30, 150_000, "Tunai", PURCHASE),
            tx("t10", "Penjualan Katering", 12, 13, 0, 450_000, "Transfer Bank", CATERING),
            tx("t11", "Penjualan Harian", 18, 19, 40, 390_000, "Tunai", SALE),
            tx("t12", "Belanja Stok Bulanan", 25, 9, 15, 900_000, "Transfer Bank", PURCHASE),
            tx("t13", "Penjualan Harian", 40, 20, 0, 1_200_000, "Tunai", SALE),
            tx("t14", "Belanja Stok Bulanan", 45, 9, 0, 350_000, "Transfer Bank", PURCHASE),
        )
    }
}
