package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.GuideStep
import com.example.mimeproductivity.model.GuideTask

// TODO: replace with GET /guides/steps?businessType= once the curriculum JSON is final.
object DummyGuideSteps {
    val steps = listOf(
        step("s1", "Ide Usaha", "Pastikan produkmu dicari orang.",
            "Tulis 3 masalah calon pembeli", "Cek harga jual pesaing terdekat",
            "Tentukan produk utama"),
        step("s2", "Rencana Usaha", "Hitung modal dan target penjualan.",
            "Hitung modal awal", "Tentukan target penjualan bulanan",
            "Buat jadwal buka toko"),
        step("s3", "Legalitas", "Urus izin dasar agar usaha resmi.",
            "Daftar NIB di OSS-RBA", "Buat NPWP usaha", "Pelajari pajak UMKM 0,5%"),
        step("s4", "Modal", "Siapkan sumber dana yang aman.",
            "Pisahkan rekening usaha dan pribadi", "Bandingkan pilihan KUR",
            "Siapkan dana cadangan 3 bulan"),
        step("s5", "Operasional", "Jalankan usaha dengan rapi tiap hari.",
            "Catat semua stok masuk", "Tetapkan stok minimum tiap produk",
            "Catat transaksi setiap hari"),
        step("s6", "Pemasaran", "Kenalkan usahamu ke lebih banyak orang.",
            "Buat akun WhatsApp Bisnis", "Daftarkan toko di Google Maps",
            "Unggah foto produk pertama"),
        step("s7", "Evaluasi", "Tinjau hasil dan perbaiki tiap bulan.",
            "Bandingkan laba dengan target", "Cari 3 produk terlaris",
            "Tulis rencana bulan depan"),
    )

    private fun step(id: String, title: String, summary: String, vararg tasks: String) =
        GuideStep(id, title, summary, tasks.mapIndexed { i, task -> GuideTask("$id-t${i + 1}", task) })
}
