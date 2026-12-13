package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Sale
import java.time.LocalDate

// TODO: replace with stock movements from the API.
// Behind "Produk Terlaris" and the runout forecast. p4 has too little history on purpose.
object DummyHomeData {
    fun sales(today: LocalDate = LocalDate.now()): List<Sale> =
        history(today, "p1", days = 42, every = 1, quantity = 3) +
            history(today, "p2", days = 42, every = 2, quantity = 4) +
            history(today, "p3", days = 35, every = 7, quantity = 1) +
            history(today, "p4", days = 10, every = 2, quantity = 1) +
            history(today, "p5", days = 42, every = 3, quantity = 2) +
            history(today, "p6", days = 42, every = 2, quantity = 2)

    private fun history(today: LocalDate, productId: String, days: Int, every: Int, quantity: Int) =
        (days downTo 1 step every).map { Sale(productId, quantity, today.minusDays(it.toLong())) }
}
