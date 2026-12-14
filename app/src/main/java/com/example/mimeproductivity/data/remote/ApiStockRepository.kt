package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.CachedTable
import com.example.mimeproductivity.data.FinanceRepository
import com.example.mimeproductivity.data.Loadable
import com.example.mimeproductivity.data.StockRepository
import com.example.mimeproductivity.data.remote.dto.ProductRequest
import com.example.mimeproductivity.data.remote.dto.RestockRequest
import com.example.mimeproductivity.data.remote.dto.SaleRequest
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.model.Sale
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private class RemoteStock {
    val products = MutableStateFlow(emptyList<Product>())
    val batches = MutableStateFlow(emptyList<ProductBatch>())
}

class ApiStockRepository private constructor(
    private val api: StockHubApi,
    private val finance: FinanceRepository,
    private val cache: RemoteStock,
    private val table: CachedTable,
) : StockRepository, Loadable by table {
    constructor(api: StockHubApi, finance: FinanceRepository) : this(api, finance, RemoteStock())

    private constructor(api: StockHubApi, finance: FinanceRepository, cache: RemoteStock) :
        this(api, finance, cache, CachedTable {
            val products = apiCall { api.products() }.getOrThrow().map { it.toModel() }
            // One request per product: the PRD has no endpoint for all batches.
            val batches = products.flatMap { product ->
                apiCall { api.batches(product.id) }.getOrThrow().map { it.toModel(product.id) }
            }
            cache.products.value = products
            cache.batches.value = batches
        })

    override val products: StateFlow<List<Product>> = cache.products.asStateFlow()
    override val batches: StateFlow<List<ProductBatch>> = cache.batches.asStateFlow()

    // The PRD has no endpoint for sales history; forecasts come from /analytics.
    override val sales: StateFlow<List<Sale>> = MutableStateFlow(emptyList<Sale>())

    // unit, label, photo and barcode have no field in the API.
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
        val request = ProductRequest(name, category.name, supplier, cost, price, minStock)
        var id = ""
        table.write { id = apiCall { api.createProduct(request) }.getOrThrow().toModel().id }
        // TODO: a failed first restock leaves the product without stock; the API cannot do both at once.
        if (quantity > 0) restock(id, quantity, expiry, code)
    }

    override suspend fun updateProduct(product: Product) {
        val category = product.categories.firstOrNull()?.name.orEmpty()
        val request = ProductRequest(
            product.name, category, product.supplier, product.cost, product.price, product.minStock,
        )
        table.write { apiAction { api.updateProduct(product.id, request) }.getOrThrow() }
    }

    override suspend fun deleteProduct(id: String) {
        table.write { apiAction { api.deleteProduct(id) }.getOrThrow() }
    }

    override suspend fun restock(productId: String, quantity: Int, expiry: LocalDate?, code: String) {
        val request = RestockRequest(quantity, expiry?.toString(), code.trim().ifEmpty { null })
        table.write { apiAction { api.restock(productId, request) }.getOrThrow() }
    }

    // The server picks the batches and records the income itself.
    override suspend fun sell(
        productId: String,
        quantity: Int,
        title: String,
        category: String,
        method: String,
    ) {
        val request = SaleRequest(productId, quantity, title)
        table.write { apiAction { api.createSale(request) }.getOrThrow() }
        finance.refresh()
    }
}
