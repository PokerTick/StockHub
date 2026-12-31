package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.model.UserProfile
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Everything loaded for one account; a new sign-in gets a new one, so no data carries over.
class RemoteData(api: StockHubApi, profile: StateFlow<UserProfile>) {
    val finance = ApiFinanceRepository(api, profile)
    val stock = ApiStockRepository(api, finance)
    val guide = ApiGuideRepository(api)

    suspend fun refresh() = coroutineScope {
        launch { finance.refresh() }
        launch { stock.refresh() }
        launch { guide.refresh() }
    }
}
