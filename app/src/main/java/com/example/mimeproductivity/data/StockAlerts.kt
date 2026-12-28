package com.example.mimeproductivity.data

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import com.example.mimeproductivity.model.StockAlert

// Derived from stock, so the bell and the notification list can never disagree.
// TODO: add server notifications once the API offers them.
val StockRepository.alerts: Flow<List<StockAlert>>
    get() = combine(products, batches) { all, stock -> StockAlert.of(all, stock, LocalDate.now()) }
