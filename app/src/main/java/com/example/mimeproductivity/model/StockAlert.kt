package com.example.mimeproductivity.model

import java.time.LocalDate

sealed interface StockAlert {
    val product: Product

    // Lower comes first: what cannot wait until tomorrow sits at the top.
    val priority: Int

    // Changes when the situation gets worse, so that is announced again.
    val key: String

    data class LowStock(override val product: Product) : StockAlert {
        override val priority get() = if (product.status == StockStatus.OUT) 1 else 2
        override val key get() = "low:${product.id}:${product.status}"
    }

    data class Expiring(
        override val product: Product,
        val batch: ProductBatch,
        val daysLeft: Long,
        val urgent: Boolean,
    ) : StockAlert {
        override val priority get() = if (urgent) 0 else 3
        override val key get() = "expiry:${batch.id}:$urgent"
    }

    companion object {
        fun of(
            products: List<Product>,
            batches: List<ProductBatch>,
            today: LocalDate,
        ): List<StockAlert> = products.flatMap { product ->
            val own = batches.filter { it.productId == product.id && it.quantity > 0 }
            // Total stock is the sum of batch quantities, the same as the stock list.
            val stocked = product.copy(stock = own.sumOf { it.quantity })
            val expiring = own.mapNotNull { batch ->
                val level = batch.expiryLevel(today)
                if (level == null || level == ExpiryLevel.SAFE) return@mapNotNull null
                Expiring(stocked, batch, batch.daysLeft(today)!!, level == ExpiryLevel.DANGER)
            }
            expiring + listOfNotNull(LowStock(stocked).takeIf { stocked.isLowStock })
        }.sortedBy { it.priority }
    }
}
