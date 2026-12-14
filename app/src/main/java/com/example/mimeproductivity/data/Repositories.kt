package com.example.mimeproductivity.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import com.example.mimeproductivity.data.db.StockHubDatabase
import com.example.mimeproductivity.data.db.seedSampleData
import kotlinx.coroutines.runBlocking

// The one place that picks implementations; point these at API versions once the backend is ready.
object Repositories {
    private lateinit var sessionStore: SessionStore
    private lateinit var database: StockHubDatabase
    lateinit var alertStore: AlertStore
        private set

    fun init(context: Context) {
        sessionStore = SessionStore(context)
        alertStore = AlertStore(context)
        database = Room.databaseBuilder(context, StockHubDatabase::class.java, "stockhub.db").build()
        // Any screen may be the first one after Android restarts the app, and it reads current
        // values at once, so the small local database is loaded before the first screen.
        runBlocking {
            database.seedSampleData()
            finance.refresh()
            stock.refresh()
            guide.refresh()
        }
    }

    val session: SessionRepository by lazy { InMemorySessionRepository(sessionStore) }
    val finance: FinanceRepository by lazy {
        RoomFinanceRepository(database.financeDao(), session.profile)
    }
    val stock: StockRepository by lazy {
        RoomStockRepository(database.stockDao(), finance) { block -> database.withTransaction { block() } }
    }
    val guide: GuideRepository by lazy { RoomGuideRepository(database.guideDao()) }
}
