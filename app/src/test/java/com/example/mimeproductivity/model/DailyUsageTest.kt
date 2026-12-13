package com.example.mimeproductivity.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailyUsageTest {
    private val today = LocalDate.of(2026, 3, 1)

    private fun recorded(createdOn: LocalDate, dated: LocalDate) = Transaction(
        "t", "t", dated.atStartOfDay(), 1000, "cash", TransactionType.SALE, createdOn = createdOn,
    )

    @Test
    fun backdatedEntriesStillCountForTheDayTheyWereRecorded() {
        val transactions = listOf(
            recorded(createdOn = today, dated = today.minusDays(3)),
            recorded(createdOn = today.minusDays(1), dated = today),
        )
        assertEquals(1, DailyUsage.of(transactions, 150, today).used)
    }

    @Test
    fun limitIsReachedAtTheLastAllowedEntry() {
        assertFalse(DailyUsage(149, 150).reached)
        assertTrue(DailyUsage(150, 150).reached)
    }
}
