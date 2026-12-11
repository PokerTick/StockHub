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
        GuideModule(
            "g4",
            "Atur Rak Stok dengan Cara FEFO",
            "Estimasi baca: 4 menit • Checklist rak",
            GuideCategory.OPERATIONS, GuideNote.RECOMMENDED, "Cocok untuk Toko Kelontong", 0
        ),
        GuideModule(
            "g5",
            "Cara Membandingkan Pemasok Sebelum Belanja",
            "Estimasi baca: 5 menit • Tabel pembanding",
            GuideCategory.SUPPLY_CHAIN, GuideNote.RECOMMENDED, "Hemat Biaya Belanja", 0
        ),
        GuideModule(
            "g6",
            "Membuat Jadwal Kerja Karyawan yang Adil",
            "Estimasi baca: 4 menit • Contoh jadwal mingguan",
            GuideCategory.MANAGEMENT, GuideNote.RECOMMENDED, "Untuk Usaha dengan Karyawan", 0
        ),
    )
}
