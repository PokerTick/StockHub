package com.example.mimeproductivity.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert

@Entity(tableName = "done_modules")
data class DoneModuleEntity(@PrimaryKey val id: String)

@Dao
interface GuideDao {
    @Query("SELECT * FROM done_modules")
    suspend fun doneModules(): List<DoneModuleEntity>

    @Upsert
    suspend fun markModuleDone(module: DoneModuleEntity)
}

@Database(entities = [DoneModuleEntity::class], version = 1, exportSchema = false)
abstract class StockHubDatabase : RoomDatabase() {
    abstract fun guideDao(): GuideDao
}
