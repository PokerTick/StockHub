package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.ProductBatch
import java.time.LocalDate

// TODO: replace with product batches from the API.
// Dates are relative to today so every expiry color stays visible in the demo.
object DummyBatchData {
    fun batches(today: LocalDate = LocalDate.now()) = listOf(
        ProductBatch("b1", "p1", "AQ-01", 24, today.plusDays(2)),
        ProductBatch("b2", "p1", "AQ-02", 24, today.plusDays(90)),
        ProductBatch("b3", "p2", "IM-01", 12, today.plusDays(10)),
        ProductBatch("b4", "p3", "BR-01", 3, null),
        ProductBatch("b5", "p4", "KB-01", 18, today.plusDays(120)),
        ProductBatch("b6", "p5", "MF-01", 24, today.plusDays(200)),
    )
}
