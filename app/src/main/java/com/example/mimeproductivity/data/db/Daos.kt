package com.example.mimeproductivity.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert

// Rows come back in the order they were added, which FEFO relies on for equal expiry dates.
@Dao
interface StockDao {
    @Query("SELECT * FROM products ORDER BY rowid")
    suspend fun products(): List<ProductEntity>

    @Query("SELECT * FROM batches ORDER BY rowid")
    suspend fun batches(): List<BatchEntity>

    @Query("SELECT * FROM sales ORDER BY rowId")
    suspend fun sales(): List<SaleEntity>

    @Upsert
    suspend fun saveProducts(products: List<ProductEntity>)

    @Upsert
    suspend fun saveBatches(batches: List<BatchEntity>)

    @Insert
    suspend fun addSales(sales: List<SaleEntity>)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProduct(id: String)

    @Query("DELETE FROM batches WHERE productId = :productId")
    suspend fun deleteBatches(productId: String)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM transactions")
    suspend fun transactions(): List<TransactionEntity>

    @Upsert
    suspend fun save(transactions: List<TransactionEntity>)
}

@Dao
interface GuideDao {
    @Query("SELECT * FROM done_modules")
    suspend fun doneModules(): List<DoneModuleEntity>

    @Query("SELECT * FROM done_tasks")
    suspend fun doneTasks(): List<DoneTaskEntity>

    @Upsert
    suspend fun markModuleDone(module: DoneModuleEntity)

    @Upsert
    suspend fun addTask(task: DoneTaskEntity)

    @Query("DELETE FROM done_tasks WHERE id = :id")
    suspend fun removeTask(id: String)
}

@Dao
interface SeedDao {
    @Query("SELECT COUNT(*) FROM seed")
    suspend fun count(): Int

    @Upsert
    suspend fun mark(seed: SeedEntity)
}
