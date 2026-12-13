package com.example.mimeproductivity.data


// The one place that picks implementations; point these at API versions once the backend is ready.
object Repositories {
    val session: SessionRepository = InMemorySessionRepository()
    val finance: FinanceRepository = InMemoryFinanceRepository(session)
    val stock: StockRepository = InMemoryStockRepository(finance)
    val guide: GuideRepository = InMemoryGuideRepository()
}
