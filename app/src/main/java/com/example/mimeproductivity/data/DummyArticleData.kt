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
        GuideArticle(
            "g4",
            listOf(
                ArticleSection(
                    "Apa itu FEFO?",
                    "FEFO (First Expired, First Out) artinya barang yang paling cepat " +
                        "kedaluwarsa dijual lebih dulu, walau datangnya belakangan.",
                ),
                ArticleSection(
                    "Susun rak dari depan",
                    "Taruh barang dengan tanggal kedaluwarsa terdekat di bagian depan rak. " +
                        "Barang baru diletakkan di belakang saat restok.",
                ),
                ArticleSection(
                    "Cek seminggu sekali",
                    "Sisihkan waktu tiap minggu untuk melihat tanggal di rak. Pakai tag " +
                        "kedaluwarsa merah dan kuning di StockHub untuk tahu barang mana yang dicek dulu.",
                ),
            ),
        ),
        GuideArticle(
            "g5",
            listOf(
                ArticleSection(
                    "Jangan hanya lihat harga",
                    "Selain harga per unit, bandingkan ongkos kirim, minimal pembelian, " +
                        "dan berapa hari barang sampai.",
                ),
                ArticleSection(
                    "Catat dalam satu tabel",
                    "Tulis 2 sampai 3 pemasok untuk barang yang sama, lalu isi harga, " +
                        "ongkir, dan waktu kirim. Pilihan termurah biasanya langsung terlihat.",
                ),
                ArticleSection(
                    "Simpan pemasok cadangan",
                    "Tetap punya satu pemasok cadangan untuk barang penting, supaya toko " +
                        "tidak kosong saat pemasok utama terlambat.",
                ),
            ),
        ),
        GuideArticle(
            "g6",
            listOf(
                ArticleSection(
                    "Mulai dari jam ramai",
                    "Lihat jam paling ramai di tokomu, lalu pastikan ada cukup orang " +
                        "yang berjaga pada jam itu.",
                ),
                ArticleSection(
                    "Bagi giliran dengan adil",
                    "Gilir hari libur dan jam malam supaya tidak selalu orang yang sama. " +
                        "Tempel jadwal di tempat yang mudah dilihat semua karyawan.",
                ),
                ArticleSection(
                    "Tinjau tiap bulan",
                    "Tanyakan kendala karyawan sebulan sekali dan ubah jadwal bila perlu. " +
                        "Jadwal yang jelas mengurangi salah paham.",
                ),
            ),
        ),
    )

    fun find(moduleId: String) = articles.find { it.moduleId == moduleId }
}
