package com.example.mimeproductivity.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatRupiahTest {
    @Test
    fun full_usesThousandDotsAndSigns() {
        assertEquals("Rp 45.000", formatRupiah(45_000))
        assertEquals("+Rp 45.000", formatRupiah(45_000, showPlus = true))
        assertEquals("-Rp 170.000", formatRupiah(-170_000))
    }

    @Test
    fun short_cutsThousands() {
        assertEquals("Rp 2.450K", formatRupiahShort(2_450_000))
        assertEquals("Rp 500", formatRupiahShort(500))
    }
}
