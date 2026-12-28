package com.example.mimeproductivity.ui.addstock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Margin
import com.example.mimeproductivity.model.Product
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AddStockViewModel(private val state: SavedStateHandle) : ViewModel() {
    val quantity = state.getStateFlow(KEY_QUANTITY, DEFAULT_QUANTITY)
    val isOwner = Repositories.session.isOwner

    // Set when the form edits an existing product instead of adding one.
    val editing: Product? = state.get<String>(AddStockActivity.EXTRA_PRODUCT_ID)?.let { id ->
        Repositories.stock.products.value.find { it.id == id }
    }

    // Starts with the saved photo when editing; a new pick replaces it.
    val photo = state.getStateFlow<String?>(KEY_PHOTO, editing?.photoUri)

    fun selectPhoto(uri: String) {
        state[KEY_PHOTO] = uri
    }

    // A scan result waits here until the screen, possibly a recreated one, puts it in the field.
    val scanned = state.getStateFlow<String?>(KEY_SCANNED, null)

    fun onScanned(code: String?) {
        state[KEY_SCANNED] = code
    }

    // The other product already using this code, if any.
    fun barcodeOwner(code: String): Product? = Repositories.stock.products.value
        .find { code.isNotBlank() && it.barcode == code.trim() && it.id != editing?.id }

    // Saved state, because Android may kill the app while the camera is open.
    private var pendingPhoto: String?
        get() = state[KEY_PENDING_PHOTO]
        set(value) {
            state[KEY_PENDING_PHOTO] = value
        }

    fun startCapture(uri: String) {
        pendingPhoto = uri
    }

    fun finishCapture(saved: Boolean) {
        if (saved) pendingPhoto?.let(::selectPhoto)
        pendingPhoto = null
    }

    // Kept here so a chosen date survives rotation.
    val expiry = state.getStateFlow<Long?>(KEY_EXPIRY, null)

    val suppliers: List<String>
        get() = Repositories.stock.products.value.map { it.supplier }
            .filter { it.isNotBlank() }.distinct().sorted()

    fun selectExpiry(date: LocalDate?) {
        state[KEY_EXPIRY] = date?.toEpochDay()
    }

    val saving = SaveAction(viewModelScope)

    private val _margin = MutableStateFlow(Margin(0, 0))
    val margin = _margin.asStateFlow()

    fun changeQuantity(delta: Int) {
        state[KEY_QUANTITY] = (quantity.value + delta).coerceIn(0, MAX_QUANTITY)
    }

    fun updatePrices(cost: String, price: String) {
        _margin.value = Margin.of(cost.toLongOrNull() ?: 0, price.toLongOrNull() ?: 0)
    }

    fun save(
        name: String,
        label: String,
        category: Category,
        unit: String,
        minStock: Int?,
        cost: Long,
        price: Long,
        supplier: String,
        code: String,
        barcode: String,
    ) = saving.run {
        val old = editing
        if (old == null) {
            Repositories.stock.addProduct(
                name.trim(), label, category, unit, quantity.value,
                minStock ?: DEFAULT_MIN_STOCK, cost, price, supplier.trim(),
                expiry.value?.let(LocalDate::ofEpochDay), code, photo.value, barcode.trim(),
            )
        } else {
            // Keep the richer label and second category unless the owner picked another one.
            val sameCategory = category == old.categories.first()
            Repositories.stock.updateProduct(
                old.copy(
                    name = name.trim(),
                    label = if (sameCategory) old.label else label,
                    categories = if (sameCategory) old.categories else setOf(category),
                    unit = unit,
                    stockUnit = if (unit == old.unit) old.stockUnit else unit.lowercase(),
                    minStock = minStock ?: old.minStock,
                    cost = cost,
                    price = price,
                    supplier = supplier.trim(),
                    photoUri = photo.value,
                    barcode = barcode.trim(),
                )
            )
        }
    }

    private companion object {
        const val DEFAULT_MIN_STOCK = 5
        const val KEY_QUANTITY = "quantity"
        const val KEY_EXPIRY = "expiry"
        const val KEY_PHOTO = "photo"
        const val KEY_PENDING_PHOTO = "pendingPhoto"
        const val KEY_SCANNED = "scanned"
        const val DEFAULT_QUANTITY = 10
        const val MAX_QUANTITY = 999_999
    }
}
