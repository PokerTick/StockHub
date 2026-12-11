package com.example.mimeproductivity.ui.stock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.DummyStockData
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.StockStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class StockState(val products: List<Product>, val filterActive: Boolean)

data class StockSummary(val total: Int, val lowStock: Int)

class StockViewModel(private val state: SavedStateHandle) : ViewModel() {
    private val query = state.getStateFlow(KEY_QUERY, "")
    private val category = state.getStateFlow<Category?>(KEY_CATEGORY, null)
    val status = state.getStateFlow<StockStatus?>(KEY_STATUS, null)
    val supplier = state.getStateFlow<String?>(KEY_SUPPLIER, null)

    val suppliers = DummyStockData.products.map { it.supplier }.distinct().sorted()

    val summary = DummyStockData.products.let { all ->
        StockSummary(all.size, all.count { it.isLowStock })
    }

    val uiState: Flow<StockState> =
        combine(query, category, status, supplier) { text, selected, wanted, from ->
            val matches = DummyStockData.products.filter {
                (selected == null || selected in it.categories) &&
                    (wanted == null || it.status == wanted) &&
                    (from == null || it.supplier == from) &&
                    it.name.contains(text.trim(), ignoreCase = true)
            }
            StockState(matches, wanted != null || from != null)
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

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_CATEGORY = "category"
        const val KEY_STATUS = "status"
        const val KEY_SUPPLIER = "supplier"
    }
}
