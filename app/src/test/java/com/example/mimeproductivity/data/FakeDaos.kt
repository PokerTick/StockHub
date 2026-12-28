package com.example.mimeproductivity.data

import com.example.mimeproductivity.data.db.BatchEntity
import com.example.mimeproductivity.data.db.DoneModuleEntity
import com.example.mimeproductivity.data.db.DoneTaskEntity
import com.example.mimeproductivity.data.db.FinanceDao
import com.example.mimeproductivity.data.db.GuideDao
import com.example.mimeproductivity.data.db.ProductEntity
import com.example.mimeproductivity.data.db.SaleEntity
import com.example.mimeproductivity.data.db.StockDao
import com.example.mimeproductivity.data.db.TransactionEntity

class FakeStockDao : StockDao {
    private val products = linkedMapOf<String, ProductEntity>()
    private val batches = linkedMapOf<String, BatchEntity>()
    private val sales = mutableListOf<SaleEntity>()

    override suspend fun products() = products.values.toList()
    override suspend fun batches() = batches.values.toList()
    override suspend fun sales() = sales.toList()

    override suspend fun saveProducts(products: List<ProductEntity>) {
        products.forEach { this.products[it.id] = it }
    }

    override suspend fun saveBatches(batches: List<BatchEntity>) {
        batches.forEach { this.batches[it.id] = it }
    }

    override suspend fun addSales(sales: List<SaleEntity>) {
        this.sales += sales
    }

    override suspend fun deleteProduct(id: String) {
        products.remove(id)
    }

    override suspend fun deleteBatches(productId: String) {
        batches.values.removeAll { it.productId == productId }
    }
}

class FakeFinanceDao : FinanceDao {
    private val rows = linkedMapOf<String, TransactionEntity>()

    override suspend fun transactions() = rows.values.toList()

    override suspend fun save(transactions: List<TransactionEntity>) {
        transactions.forEach { rows[it.id] = it }
    }
}

class FakeGuideDao : GuideDao {
    private val modules = linkedSetOf<DoneModuleEntity>()
    private val tasks = linkedSetOf<DoneTaskEntity>()

    override suspend fun doneModules() = modules.toList()
    override suspend fun doneTasks() = tasks.toList()

    override suspend fun markModuleDone(module: DoneModuleEntity) {
        modules += module
    }

    override suspend fun addTask(task: DoneTaskEntity) {
        tasks += task
    }

    override suspend fun removeTask(id: String) {
        tasks.removeAll { it.id == id }
    }
}
