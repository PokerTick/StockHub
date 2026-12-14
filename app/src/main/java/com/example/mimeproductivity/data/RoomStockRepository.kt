package com.example.mimeproductivity.data

import com.example.mimeproductivity.data.db.StockDao
import com.example.mimeproductivity.data.db.toEntity
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.model.Sale
import com.example.mimeproductivity.model.sellFefo
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private class StockCache {
    val products = MutableStateFlow(emptyList<Product>())
    val batches = MutableStateFlow(emptyList<ProductBatch>())
    val sales = MutableStateFlow(emptyList<Sale>())
}

// TODO: sync with the inventory API once it is ready.
class RoomStockRepository private constructor(
    private val dao: StockDao,
    private val finance: FinanceRepository,
    private val inTransaction: suspend (suspend () -> Unit) -> Unit,
    private val cache: StockCache,
    private val table: CachedTable,
) : StockRepository, Loadable by table {
    constructor(
        dao: StockDao,
        finance: FinanceRepository,
        inTransaction: suspend (suspend () -> Unit) -> Unit,
    ) : this(dao, finance, inTransaction, StockCache())

    private constructor(
        dao: StockDao,
        finance: FinanceRepository,
        inTransaction: suspend (suspend () -> Unit) -> Unit,
        cache: StockCache,
    ) : this(dao, finance, inTransaction, cache, CachedTable {
        cache.products.value = dao.products().map { it.toModel() }
        cache.batches.value = dao.batches().map { it.toModel() }
        cache.sales.value = dao.sales().map { it.toModel() }
    })

    override val products: StateFlow<List<Product>> = cache.products.asStateFlow()
    override val batches: StateFlow<List<ProductBatch>> = cache.batches.asStateFlow()
    override val sales: StateFlow<List<Sale>> = cache.sales.asStateFlow()

    override suspend fun addProduct(
        name: String,
        label: String,
        category: Category,
        unit: String,
        quantity: Int,
        minStock: Int,
        cost: Long,
        price: Long,
        supplier: String,
        expiry: LocalDate?,
        code: String,
        photoUri: String?,
        barcode: String,
    ) {
        val product = Product(
            "p${System.currentTimeMillis()}", name, label, setOf(category), unit, price, cost,
            stock = 0, stockUnit = unit.lowercase(), minStock = minStock, supplier = supplier,
            photoUri = photoUri, barcode = barcode,
        )
        table.write {
            inTransaction {
                dao.saveProducts(listOf(product.toEntity()))
                if (quantity > 0) dao.saveBatches(listOf(newBatch(product.id, quantity, expiry, code)))
            }
        }
    }

    override suspend fun updateProduct(product: Product) {
        table.write { dao.saveProducts(listOf(product.toEntity())) }
    }

    override suspend fun deleteProduct(id: String) {
        table.write {
            inTransaction {
                dao.deleteProduct(id)
                dao.deleteBatches(id)
            }
        }
    }

    override suspend fun restock(productId: String, quantity: Int, expiry: LocalDate?, code: String) {
        table.write { dao.saveBatches(listOf(newBatch(productId, quantity, expiry, code))) }
    }

    override suspend fun sell(
        productId: String,
        quantity: Int,
        title: String,
        category: String,
        method: String,
    ) {
        val product = products.value.first { it.id == productId }
        finance.ensureWithinDailyLimit()
        table.write {
            val remaining = batches.value.sellFefo(productId, quantity)
            // Stock must not leave the shelf unless its income is recorded too.
            inTransaction {
                dao.saveBatches(remaining.map { it.toEntity() })
                dao.addSales(listOf(Sale(productId, quantity, LocalDate.now()).toEntity()))
                finance.add(
                    title, LocalDateTime.now(), product.price * quantity, method,
                    income = true, category = category, note = "",
                )
            }
        }
    }

    private fun newBatch(productId: String, quantity: Int, expiry: LocalDate?, code: String) =
        ProductBatch(
            "b${System.nanoTime()}",
            productId,
            code.trim().ifEmpty { "R-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) },
            quantity,
            expiry,
        ).toEntity()
}
