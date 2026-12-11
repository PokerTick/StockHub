package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.ArticleSection
import com.example.mimeproductivity.model.GuideArticle

// TODO: replace with GET /knowledge/modules; this text is sample content, not reviewed guidance.
object DummyArticleData {
    private val articles = listOf(
        GuideArticle(
            "g1",
            listOf(
                ArticleSection(
                    "Apa itu NIB?",
                    "Nomor Induk Berusaha (NIB) adalah identitas resmi pelaku usaha. " +
                        "Untuk usaha mikro dan kecil, NIB bisa dipakai sebagai dasar " +
                        "menjalankan usaha dan membuka akses ke program pemerintah.",
                ),
                ArticleSection(
                    "Siapkan dulu",
                    "Siapkan KTP, NPWP bila sudah punya, alamat usaha, dan email aktif. " +
                        "Tentukan juga jenis kegiatan usahamu agar mudah memilih kode KBLI.",
                ),
                ArticleSection(
                    "Langkah singkat",
                    "Buat akun di situs OSS resmi, isi data pelaku usaha, pilih kegiatan " +
                        "usaha, lalu terbitkan NIB. Simpan dokumen NIB yang terbit di tempat aman.",
                ),
            ),
        ),
        GuideArticle(
            "g2",
            listOf(
                ArticleSection(
                    "Lengkapi profil bisnis",
                    "Isi nama toko, jam buka, alamat, dan deskripsi singkat. " +
                        "Profil yang lengkap membuat pembeli lebih percaya.",
                ),
                ArticleSection(
                    "Pakai katalog dan balasan cepat",
                    "Masukkan produk terlaris ke katalog. Siapkan balasan cepat untuk " +
                        "pertanyaan yang sering muncul, misalnya harga dan ongkos kirim.",
                ),
                ArticleSection(
                    "Jaga hubungan pelanggan",
                    "Kirim info promo secukupnya ke pelanggan yang setuju menerima pesan. " +
                        "Terlalu sering mengirim pesan bisa membuat pelanggan tidak nyaman.",
                ),
            ),
        ),
        GuideArticle(
            "g3",
            listOf(
                ArticleSection(
                    "Kenapa harus dipisah?",
                    "Jika uang pribadi dan uang warung bercampur, sulit tahu apakah usaha " +
                        "benar-benar untung. Pemisahan membuat laba lebih mudah dihitung.",
                ),
                ArticleSection(
                    "Mulai dari hal kecil",
                    "Pakai dompet atau rekening khusus untuk kas warung. Catat setiap uang " +
                        "masuk dan keluar, sekecil apa pun.",
                ),
                ArticleSection(
                    "Gaji dirimu sendiri",
                    "Tentukan jumlah tetap yang kamu ambil dari usaha setiap minggu atau " +
                        "bulan. Sisanya tetap di kas untuk modal dan belanja stok.",
                ),
            ),
        ),
    )

    fun find(moduleId: String) = articles.find { it.moduleId == moduleId }
}
