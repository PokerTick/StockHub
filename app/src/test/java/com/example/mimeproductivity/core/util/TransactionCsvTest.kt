package com.example.mimeproductivity.core.util

import java.time.LocalDateTime
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.mimeproductivity.model.Transaction
import com.example.mimeproductivity.model.TransactionType

class TransactionCsvTest {
    private fun csv(title: String, type: TransactionType) = TransactionCsv.build(
        listOf(Transaction("t1", title, LocalDateTime.of(2026, 12, 12, 9, 5), 1500, "Tunai", type))
    )

    @Test
    fun expense_isNegative() {
        val row = "2026-12-12 09:05;Pengeluaran;\"Gas\";\"\";\"Tunai\";-1500;\"\""
        assertTrue(row in csv("Gas", TransactionType.PURCHASE))
    }

    @Test
    fun typedText_isQuotedAndNeverAFormula() {
        assertTrue("\"'=1+1\"" in csv("=1+1", TransactionType.SALE))
        assertTrue("\"a;\"\"b\"\"\"" in csv("a;\"b\"", TransactionType.SALE))
    }
}
