export type KnowledgeCategory =
  | 'LEGAL'
  | 'FINANCE'
  | 'OPERATIONS'
  | 'SUPPLY_CHAIN'
  | 'MARKETING'
  | 'MANAGEMENT';

export type KnowledgeNoteBadge = 'OFFICIAL' | 'RATING' | 'RECOMMENDED';

export interface KnowledgeArticleSection {
  heading: string;
  body: string;
}

export interface KnowledgeModuleItem {
  id: string;
  title: string;
  info: string;
  category: KnowledgeCategory;
  categoryLabel: string;
  readTimeMinutes: number;
  note: KnowledgeNoteBadge;
  noteText: string;
  sections: KnowledgeArticleSection[];
}

export const KNOWLEDGE_MODULES: KnowledgeModuleItem[] = [
  {
    id: 'g1',
    title: 'Cara Cepat Urus NIB Gratis via OSS-RBA',
    info: 'Estimasi baca: 4 menit • Panduan praktis',
    category: 'LEGAL',
    categoryLabel: 'Legalitas & Pajak',
    readTimeMinutes: 4,
    note: 'OFFICIAL',
    noteText: 'Panduan Resmi',
    sections: [
      {
        heading: 'Apa itu NIB?',
        body: 'Nomor Induk Berusaha (NIB) adalah identitas resmi pelaku usaha. Untuk usaha mikro dan kecil, NIB bisa dipakai sebagai dasar menjalankan usaha dan membuka akses ke program pemerintah.',
      },
      {
        heading: 'Siapkan dulu',
        body: 'Siapkan KTP, NPWP bila sudah punya, alamat usaha, dan email aktif. Tentukan juga jenis kegiatan usahamu agar mudah memilih kode KBLI.',
      },
      {
        heading: 'Langkah singkat',
        body: 'Buat akun di situs OSS resmi, isi data pelaku usaha, pilih kegiatan usaha, lalu terbitkan NIB. Simpan dokumen NIB yang terbit di tempat aman.',
      },
    ],
  },
  {
    id: 'g2',
    title: 'Strategi Jualan Melalui WhatsApp Bisnis',
    info: 'Estimasi baca: 6 menit • Template chat siap pakai',
    category: 'MARKETING',
    categoryLabel: 'Marketing',
    readTimeMinutes: 6,
    note: 'RATING',
    noteText: 'Rating 4.9 (1.2k UMKM)',
    sections: [
      {
        heading: 'Lengkapi profil bisnis',
        body: 'Isi nama toko, jam buka, alamat, dan deskripsi singkat. Profil yang lengkap membuat pembeli lebih percaya.',
      },
      {
        heading: 'Pakai katalog dan balasan cepat',
        body: 'Masukkan produk terlaris ke katalog. Siapkan balasan cepat untuk pertanyaan yang sering muncul, misalnya harga dan ongkos kirim.',
      },
      {
        heading: 'Jaga hubungan pelanggan',
        body: 'Kirim info promo secukupnya ke pelanggan yang setuju menerima pesan. Terlalu sering mengirim pesan bisa membuat pelanggan tidak nyaman.',
      },
    ],
  },
  {
    id: 'g3',
    title: 'Trik Memisahkan Dompet Pribadi dan Kas Warung',
    info: 'Estimasi baca: 3 menit • Rumus otomatis',
    category: 'FINANCE',
    categoryLabel: 'Finance',
    readTimeMinutes: 3,
    note: 'RECOMMENDED',
    noteText: 'Rekomendasi Minggu Ini',
    sections: [
      {
        heading: 'Kenapa harus dipisah?',
        body: 'Jika uang pribadi dan uang warung bercampur, sulit tahu apakah usaha benar-benar untung. Pemisahan membuat laba lebih mudah dihitung.',
      },
      {
        heading: 'Mulai dari hal kecil',
        body: 'Pakai dompet atau rekening khusus untuk kas warung. Catat setiap uang masuk dan keluar, sekecil apa pun.',
      },
      {
        heading: 'Gaji dirimu sendiri',
        body: 'Tentukan jumlah tetap yang kamu ambil dari usaha setiap minggu atau bulan. Sisanya tetap di kas untuk modal dan belanja stok.',
      },
    ],
  },
  {
    id: 'g4',
    title: 'Atur Rak Stok dengan Cara FEFO',
    info: 'Estimasi baca: 4 menit • Checklist rak',
    category: 'OPERATIONS',
    categoryLabel: 'Operation',
    readTimeMinutes: 4,
    note: 'RECOMMENDED',
    noteText: 'Cocok untuk Toko Kelontong',
    sections: [
      {
        heading: 'Apa itu FEFO?',
        body: 'FEFO (First Expired, First Out) artinya barang yang paling cepat kedaluwarsa dijual lebih dulu, walau datangnya belakangan.',
      },
      {
        heading: 'Susun rak dari depan',
        body: 'Taruh barang dengan tanggal kedaluwarsa terdekat di bagian depan rak. Barang baru diletakkan di belakang saat restok.',
      },
      {
        heading: 'Cek seminggu sekali',
        body: 'Sisihkan waktu tiap minggu untuk melihat tanggal di rak. Pakai tag kedaluwarsa merah dan kuning di StockHub untuk tahu barang mana yang dicek dulu.',
      },
    ],
  },
  {
    id: 'g5',
    title: 'Cara Membandingkan Pemasok Sebelum Belanja',
    info: 'Estimasi baca: 5 menit • Tabel pembanding',
    category: 'SUPPLY_CHAIN',
    categoryLabel: 'Supply Chain',
    readTimeMinutes: 5,
    note: 'RECOMMENDED',
    noteText: 'Hemat Biaya Belanja',
    sections: [
      {
        heading: 'Jangan hanya lihat harga',
        body: 'Selain harga per unit, bandingkan ongkos kirim, minimal pembelian, dan berapa hari barang sampai.',
      },
      {
        heading: 'Catat dalam satu tabel',
        body: 'Tulis 2 sampai 3 pemasok untuk barang yang sama, lalu isi harga, ongkir, dan waktu kirim. Pilihan termurah biasanya langsung terlihat.',
      },
      {
        heading: 'Simpan pemasok cadangan',
        body: 'Tetap punya satu pemasok cadangan untuk barang penting, supaya toko tidak kosong saat pemasok utama terlambat.',
      },
    ],
  },
  {
    id: 'g6',
    title: 'Membuat Jadwal Kerja Karyawan yang Adil',
    info: 'Estimasi baca: 4 menit • Contoh jadwal mingguan',
    category: 'MANAGEMENT',
    categoryLabel: 'Management',
    readTimeMinutes: 4,
    note: 'RECOMMENDED',
    noteText: 'Untuk Usaha dengan Karyawan',
    sections: [
      {
        heading: 'Mulai dari jam ramai',
        body: 'Lihat jam paling ramai di tokomu, lalu pastikan ada cukup orang yang berjaga pada jam itu.',
      },
      {
        heading: 'Bagi giliran dengan adil',
        body: 'Gilir hari libur dan jam malam supaya tidak selalu orang yang sama. Tempel jadwal di tempat yang mudah dilihat semua karyawan.',
      },
      {
        heading: 'Tinjau tiap bulan',
        body: 'Tanyakan kendala karyawan sebulan sekali dan ubah jadwal bila perlu. Jadwal yang jelas mengurangi salah paham.',
      },
    ],
  },
];
