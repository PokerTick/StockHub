package com.example.mimeproductivity.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.model.Sale
import com.example.mimeproductivity.model.Transaction
import com.example.mimeproductivity.model.TransactionType
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val label: String,
    val categories: Set<Category>,
    val unit: String,
    val price: Long,
    val cost: Long,
    val stock: Int,
    val stockUnit: String,
    val minStock: Int,
    val supplier: String,
    val photoUri: String?,
    val barcode: String,
) {
    fun toModel() = Product(
        id, name, label, categories, unit, price, cost, stock, stockUnit, minStock, supplier,
        photoUri, barcode,
    )
}

fun Product.toEntity() = ProductEntity(
    id, name, label, categories, unit, price, cost, stock, stockUnit, minStock, supplier,
    photoUri, barcode,
)

@Entity(tableName = "batches")
data class BatchEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val code: String,
    val quantity: Int,
    val expiry: LocalDate?,
) {
    fun toModel() = ProductBatch(id, productId, code, quantity, expiry)
}

fun ProductBatch.toEntity() = BatchEntity(id, productId, code, quantity, expiry)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val productId: String,
    val quantity: Int,
    val date: LocalDate,
) {
    fun toModel() = Sale(productId, quantity, date)
}

fun Sale.toEntity() = SaleEntity(productId = productId, quantity = quantity, date = date)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dateTime: LocalDateTime,
    val amount: Long,
    val method: String,
    val type: TransactionType,
    val category: String,
    val note: String,
    val createdOn: LocalDate,
) {
    fun toModel() = Transaction(id, title, dateTime, amount, method, type, category, note, createdOn)
}

fun Transaction.toEntity() =
    TransactionEntity(id, title, dateTime, amount, method, type, category, note, createdOn)

@Entity(tableName = "done_modules")
data class DoneModuleEntity(@PrimaryKey val id: String)

@Entity(tableName = "done_tasks")
data class DoneTaskEntity(@PrimaryKey val id: String)

// Its single row says the sample data was already inserted, so deleted samples stay deleted.
@Entity(tableName = "seed")
data class SeedEntity(@PrimaryKey val id: Int = 1)
