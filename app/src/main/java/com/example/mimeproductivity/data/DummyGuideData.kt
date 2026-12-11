package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.GuideCategory
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.model.GuideNote

// TODO: replace with API data.
object DummyGuideData {
    val modules = listOf(
        GuideModule(
            "g1",
            "Cara Cepat Urus NIB Gratis via OSS-RBA", "Estimasi baca: 4 menit • Video praktis",
            GuideCategory.LEGAL, GuideNote.OFFICIAL, "Panduan Resmi", 25
        ),
        GuideModule(
            "g2",
            "Strategi Jualan Melalui WhatsApp Bisnis",
            "Estimasi baca: 6 menit • Template chat siap pakai",
            GuideCategory.MARKETING, GuideNote.RATING, "Rating 4.9 (1.2k UMKM)", 0
        ),
        GuideModule(
            "g3",
            "Trik Memisahkan Dompet Pribadi dan Kas Warung",
            "Estimasi baca: 3 menit • Rumus otomatis",
            GuideCategory.FINANCE, GuideNote.RECOMMENDED, "Rekomendasi Minggu Ini", 0
        ),
    )
}
