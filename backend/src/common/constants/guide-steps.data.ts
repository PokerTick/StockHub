import { BusinessType } from '@prisma/client';

export interface GuideTaskItem {
  id: string;
  title: string;
}

export interface GuideStepItem {
  id: string;
  order: number;
  title: string;
  summary: string;
  recommendedFor?: BusinessType[];
  tasks: GuideTaskItem[];
}

export const UMKM_GUIDE_STEPS: GuideStepItem[] = [
  {
    id: 's1',
    order: 1,
    title: 'Ide Usaha',
    summary: 'Pastikan produkmu dicari orang.',
    tasks: [
      { id: 's1-t1', title: 'Tulis 3 masalah calon pembeli' },
      { id: 's1-t2', title: 'Cek harga jual pesaing terdekat' },
      { id: 's1-t3', title: 'Tentukan produk utama' },
    ],
  },
  {
    id: 's2',
    order: 2,
    title: 'Rencana Usaha',
    summary: 'Hitung modal dan target penjualan.',
    tasks: [
      { id: 's2-t1', title: 'Hitung modal awal' },
      { id: 's2-t2', title: 'Tentukan target penjualan bulanan' },
      { id: 's2-t3', title: 'Buat jadwal buka toko' },
    ],
  },
  {
    id: 's3',
    order: 3,
    title: 'Legalitas',
    summary: 'Urus izin dasar agar usaha resmi.',
    tasks: [
      { id: 's3-t1', title: 'Daftar NIB di OSS-RBA' },
      { id: 's3-t2', title: 'Buat NPWP usaha' },
      { id: 's3-t3', title: 'Pelajari pajak UMKM 0,5%' },
    ],
  },
  {
    id: 's4',
    order: 4,
    title: 'Modal',
    summary: 'Siapkan sumber dana yang aman.',
    tasks: [
      { id: 's4-t1', title: 'Pisahkan rekening usaha dan pribadi' },
      { id: 's4-t2', title: 'Bandingkan pilihan KUR' },
      { id: 's4-t3', title: 'Siapkan dana cadangan 3 bulan' },
    ],
  },
  {
    id: 's5',
    order: 5,
    title: 'Operasional',
    summary: 'Jalankan usaha dengan rapi tiap hari.',
    tasks: [
      { id: 's5-t1', title: 'Catat semua stok masuk' },
      { id: 's5-t2', title: 'Tetapkan stok minimum tiap produk' },
      { id: 's5-t3', title: 'Catat transaksi setiap hari' },
    ],
  },
  {
    id: 's6',
    order: 6,
    title: 'Pemasaran',
    summary: 'Kenalkan usahamu ke lebih banyak orang.',
    tasks: [
      { id: 's6-t1', title: 'Buat akun WhatsApp Bisnis' },
      { id: 's6-t2', title: 'Daftarkan toko di Google Maps' },
      { id: 's6-t3', title: 'Unggah foto produk pertama' },
    ],
  },
  {
    id: 's7',
    order: 7,
    title: 'Evaluasi',
    summary: 'Tinjau hasil dan perbaiki tiap bulan.',
    tasks: [
      { id: 's7-t1', title: 'Bandingkan laba dengan target' },
      { id: 's7-t2', title: 'Cari 3 produk terlaris' },
      { id: 's7-t3', title: 'Tulis rencana bulan depan' },
    ],
  },
];
