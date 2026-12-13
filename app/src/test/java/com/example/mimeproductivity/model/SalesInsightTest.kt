package com.example.mimeproductivity.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SalesInsightTest {
    private val today = LocalDate.of(2026, 3, 1)

    // One sale a day for the last `days` days, ending today.
    private fun daily(days: Int, quantity: Int, productId: String = "p1") =
        (0 until days).map { Sale(productId, quantity, today.minusDays(it.toLong())) }

    private fun product(id: String, price: Long) =
        Product(id, id, "", emptySet(), "pcs", price, 0, 10, "pcs", 0, "")

    @Test
    fun soldPerProductCountsOnlyTheWindow() {
        val sales = daily(40, 1) + Sale("p2", 3, today.minusDays(30))
        assertEquals(mapOf("p1" to 30), sales.soldPerProduct(30, today))
    }

    @Test
    fun topProductsAreRankedByUnitsAndSkipUnsold() {
        val products = listOf(product("a", 1000), product("b", 500), product("c", 100))
        val top = TopProduct.of(products, mapOf("a" to 2, "b" to 9), count = 3)
        assertEquals(listOf("b", "a"), top.map { it.productId })
        assertEquals(4500L, top.first().total)
    }

    @Test
    fun forecastNeedsFourWeeksOfHistory() {
        assertEquals(StockForecast.NotEnoughData, StockForecast.of(daily(27, 2), "p1", 10, today))
        assertEquals(StockForecast.DaysLeft(5), StockForecast.of(daily(28, 2), "p1", 10, today))
    }

    @Test
    fun forecastAveragesAtMostEightWeeks() {
        val olderAndBusier = daily(56, 1) + Sale("p1", 500, today.minusDays(90))
        assertEquals(StockForecast.DaysLeft(10), StockForecast.of(olderAndBusier, "p1", 10, today))
    }

    @Test
    fun forecastHandlesNoRecentSalesAndEmptyStock() {
        val old = listOf(Sale("p1", 5, today.minusDays(100)))
        assertEquals(StockForecast.NoRecentSales, StockForecast.of(old, "p1", 10, today))
        assertEquals(StockForecast.SoldOut, StockForecast.of(old, "p1", 0, today))
    }
}
