package com.example.mimeproductivity.ui.stock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.DummyBatchData
import com.example.mimeproductivity.data.DummyStockData
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.model.StockStatus
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

data class StockItem(val product: Product, val nearestBatch: ProductBatch?)

data class StockState(val items: List<StockItem>, val filterActive: Boolean)

data class StockSummary(val total: Int, val lowStock: Int)

class StockViewModel(private val state: SavedStateHandle) : ViewModel() {
    private val query = state.getStateFlow(KEY_QUERY, "")
    private val category = state.getStateFlow<Category?>(KEY_CATEGORY, null)
    val status = state.getStateFlow<StockStatus?>(KEY_STATUS, null)
    val supplier = state.getStateFlow<String?>(KEY_SUPPLIER, null)

    // TODO: restocks live in memory only (lost when the app process ends) until POST /inventory/restock exists.
    private val _batches = MutableStateFlow<List<ProductBatch>>(DummyBatchData.batches())
    val batches: StateFlow<List<ProductBatch>> = _batches.asStateFlow()

    // Total stock is the sum of batch quantities, like cached_total_stock in the PRD.
    private val items: Flow<List<StockItem>> = batches.map { all ->
        val today = LocalDate.now()
        DummyStockData.products.map { product ->
            val own = all.filter { it.productId == product.id && it.quantity > 0 }
            StockItem(
                product.copy(stock = own.sumOf { it.quantity }),
                own.filter { it.expiry != null }.minByOrNull { it.expiry!! }
                    ?.takeIf { it.expiryLevel(today) != null },
            )
        }
    }

    val suppliers = DummyStockData.products.map { it.supplier }.distinct().sorted()

    val summary: Flow<StockSummary> = items.map { all ->
        StockSummary(all.size, all.count { it.product.isLowStock })
    }

    val uiState: Flow<StockState> =
        combine(items, query, category, status, supplier) { all, text, selected, wanted, from ->
            val matches = all.filter { (product) ->
                (selected == null || selected in product.categories) &&
                    (wanted == null || product.status == wanted) &&
                    (from == null || product.supplier == from) &&
                    product.name.contains(text.trim(), ignoreCase = true)
            }
            StockState(matches, wanted != null || from != null)
        }

    fun product(id: String): Flow<StockItem?> = items.map { all -> all.find { it.product.id == id } }

    fun batchesOf(id: String): Flow<List<ProductBatch>> = batches.map { all ->
        all.filter { it.productId == id && it.quantity > 0 }
            .sortedWith(compareBy(nullsLast<LocalDate>()) { it.expiry })
    }

    fun search(text: String) {
        state[KEY_QUERY] = text
    }

    fun select(selected: Category?) {
        state[KEY_CATEGORY] = selected
    }

    fun applyFilter(wanted: StockStatus?, from: String?) {
        state[KEY_STATUS] = wanted
        state[KEY_SUPPLIER] = from
    }

    fun restock(productId: String, quantity: Int, expiry: LocalDate?, code: String) {
        _batches.update { all ->
            all + ProductBatch("b${all.size + 1}", productId, code, quantity, expiry)
        }
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_CATEGORY = "category"
        const val KEY_STATUS = "status"
        const val KEY_SUPPLIER = "supplier"
    }
}
