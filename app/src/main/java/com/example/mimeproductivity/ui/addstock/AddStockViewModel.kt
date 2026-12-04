package com.example.mimeproductivity.ui.addstock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.model.Margin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AddStockViewModel(private val state: SavedStateHandle) : ViewModel() {
    val quantity = state.getStateFlow(KEY_QUANTITY, DEFAULT_QUANTITY)

    private val _margin = MutableStateFlow(Margin(0, 0))
    val margin = _margin.asStateFlow()

    fun changeQuantity(delta: Int) {
        state[KEY_QUANTITY] = (quantity.value + delta).coerceIn(0, MAX_QUANTITY)
    }

    fun updatePrices(cost: String, price: String) {
        _margin.value = Margin.of(cost.toLongOrNull() ?: 0, price.toLongOrNull() ?: 0)
    }

    private companion object {
        const val KEY_QUANTITY = "quantity"
        const val DEFAULT_QUANTITY = 10
        const val MAX_QUANTITY = 999_999
    }
}
