package com.example.mimeproductivity.data

import com.example.mimeproductivity.core.state.DailyLimitException
import com.example.mimeproductivity.model.Category
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RoomRepositoryTest {
    private val profile = MutableStateFlow(DummyProfileData.profile.copy(dailyLimit = 2, isPremium = false))
    private val financeDao = FakeFinanceDao()
    private val stockDao = FakeStockDao()
    private val finance = RoomFinanceRepository(financeDao, profile)
    private val stock = RoomStockRepository(stockDao, finance) { it() }

    private suspend fun addTea(quantity: Int, expiry: LocalDate?) = stock.addProduct(
        "Teh", "Minuman", Category.DRINK, "Pcs", quantity, 2, 2000, 3000, "", expiry, "A", null, "899",
    )

    private suspend fun record(note: String = "") =
        finance.add("Gas", LocalDateTime.now(), 1000, "Tunai", false, "Lainnya", note)

    @Test
    fun savedDataSurvivesANewRepository() = runBlocking {
        addTea(5, null)
        record("titip")

        val reopenedFinance = RoomFinanceRepository(financeDao, profile).apply { refresh() }
        val reopenedStock = RoomStockRepository(stockDao, reopenedFinance) { it() }.apply { refresh() }

        assertEquals("899", reopenedStock.products.value.single().barcode)
        assertEquals(5, reopenedStock.batches.value.single().quantity)
        assertEquals("titip", reopenedFinance.transactions.value.single().note)
    }

    @Test
    fun selling_takesTheSoonestExpiryAndRecordsIncome() = runBlocking {
        addTea(3, LocalDate.now().plusDays(30))
        val id = stock.products.value.single().id
        stock.restock(id, 2, LocalDate.now().plusDays(5), "B")

        stock.sell(id, 3, "Teh", "Penjualan", "Tunai")

        assertEquals(listOf(2, 0), stock.batches.value.map { it.quantity })
        assertEquals(9000L, finance.transactions.value.single().amount)
        assertEquals(3, stock.sales.value.single().quantity)
    }

    @Test
    fun dailyLimit_stopsSalesAndEntries() = runBlocking {
        addTea(5, null)
        record()
        Thread.sleep(2)
        record()

        assertThrows(DailyLimitException::class.java) {
            runBlocking { stock.sell(stock.products.value.single().id, 1, "Teh", "Penjualan", "Tunai") }
        }
        assertEquals(5, stock.batches.value.single().quantity)
        assertEquals(2, finance.transactions.value.size)
    }

    @Test
    fun deletingAProduct_removesItsBatches() = runBlocking {
        addTea(5, null)

        stock.deleteProduct(stock.products.value.single().id)

        assertEquals(0, stock.batches.value.size)
    }

    @Test
    fun guideProgressIsSaved() = runBlocking {
        val dao = FakeGuideDao()
        RoomGuideRepository(dao).setTaskDone("task", true)
        RoomGuideRepository(dao).markModuleDone("module")

        val reopened = RoomGuideRepository(dao).apply { refresh() }

        assertEquals(setOf("task"), reopened.doneTasks.value)
        assertEquals(listOf("module"), dao.doneModules().map { it.id })
    }
}
