package com.example.mimeproductivity.data

import android.content.Context

// The one place that picks implementations; point these at API versions once the backend is ready.
object Repositories {
    private lateinit var sessionStore: SessionStore

    fun init(context: Context) {
        sessionStore = SessionStore(context)
    }

    val session: SessionRepository by lazy { InMemorySessionRepository(sessionStore) }
    val finance: FinanceRepository by lazy { InMemoryFinanceRepository(session) }
    val stock: StockRepository by lazy { InMemoryStockRepository(finance) }
    val guide: GuideRepository by lazy { InMemoryGuideRepository() }
}
