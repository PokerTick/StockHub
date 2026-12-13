package com.example.mimeproductivity.data


// The one place that picks implementations; point these at API versions once the backend is ready.
object Repositories {
    val finance: FinanceRepository = InMemoryFinanceRepository()
    val stock: StockRepository = InMemoryStockRepository(finance)
    val guide: GuideRepository = InMemoryGuideRepository()
    val session: SessionRepository = InMemorySessionRepository()
}
