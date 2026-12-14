package com.example.mimeproductivity.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.withTransaction
import com.example.mimeproductivity.data.DummyBatchData
import com.example.mimeproductivity.data.DummyFinanceData
import com.example.mimeproductivity.data.DummyHomeData
import com.example.mimeproductivity.data.DummyStockData

// TODO: add migrations before the first release that must keep a user's data.
@Database(
    entities = [
        ProductEntity::class, BatchEntity::class, SaleEntity::class, TransactionEntity::class,
        DoneModuleEntity::class, DoneTaskEntity::class, SeedEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class StockHubDatabase : RoomDatabase() {
    abstract fun stockDao(): StockDao
    abstract fun financeDao(): FinanceDao
    abstract fun guideDao(): GuideDao
    abstract fun seedDao(): SeedDao
}

// TODO: remove the sample data once the API provides the real records.
suspend fun StockHubDatabase.seedSampleData() = withTransaction {
    if (seedDao().count() == 0) {
        stockDao().saveProducts(DummyStockData.products.map { it.toEntity() })
        stockDao().saveBatches(DummyBatchData.batches().map { it.toEntity() })
        stockDao().addSales(DummyHomeData.sales().map { it.toEntity() })
        financeDao().save(DummyFinanceData.transactions().map { it.toEntity() })
        seedDao().mark(SeedEntity())
    }
}
