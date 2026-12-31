package com.example.mimeproductivity.core.util

import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.StockStatus

object StockCsv {
    fun build(products: List<Product>): String = Csv.build(
        listOf("Nama", "Barcode", "Kategori", "Stok", "Satuan", "Stok Minimum", "Harga Beli", "Harga Jual", "Supplier", "Status"),
        products.map {
            listOf(
                Csv.text(it.name),
                Csv.text(it.barcode),
                Csv.text(it.label),
                it.stock.toString(),
                Csv.text(it.stockUnit),
                it.minStock.toString(),
                it.cost.toString(),
                it.price.toString(),
                Csv.text(it.supplier),
                when (it.status) {
                    StockStatus.OUT -> "Habis"
                    StockStatus.LOW -> "Menipis"
                    StockStatus.SAFE -> "Aman"
                },
            )
        },
    )
}
