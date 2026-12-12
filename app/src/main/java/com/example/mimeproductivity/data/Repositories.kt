package com.example.mimeproductivity.data


// The one place that picks implementations; point these at API versions once the backend is ready.
object Repositories {
    val stock: StockRepository = InMemoryStockRepository()
    val finance: FinanceRepository = InMemoryFinanceRepository()
    val guide: GuideRepository = InMemoryGuideRepository()
    val session: SessionRepository = InMemorySessionRepository()
}
