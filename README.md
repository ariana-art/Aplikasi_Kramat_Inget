# Aplikasi Kramat Inget

Aplikasi Android offline untuk petugas dalam mencatat dan mengingatkan **Tagihan** maupun **Kunjungan** anggota serta jadwal **Rembug**.

## Fitur Utama
- **100% Offline di Memori HP** — tidak memerlukan login cloud atau internet untuk penggunaan harian.
- **Data Bawaan Siap Pakai** — 17 Desa, 152 Rembug, dan 4.110 Anggota sudah dimuat otomatis.
- **Form Pengingat Simpel (4 Langkah)**:
  1. Keperluan (`Tagihan` atau `Kunjungan`)
  2. Rembug (dengan pencarian & filter Desa)
  3. Anggota (otomatis terfilter sesuai Rembug yang dipilih)
  4. Tanggal dan Jam
- **Tab Histori Tagih** — mencatat riwayat tagihan dan kunjungan yang sudah selesai.
- **Opsi Notifikasi Lengkap** — gaya **Singkat**, **Lengkap** (tombol cepat Selesai & Tunda), dan **Full Layar** (alarm layar penuh), pilihan suara (**Bawaan**, **Alarm**, **Nada Dering**, **Pilih di HP**, atau **Hening**), getar, layar kunci, serta durasi tunda (snooze).
- **Semi-Online (Antrean Kirim Otomatis)** — semua input (jadwal, chat, rembug, anggota, bukti transfer, report foto, termasuk penghapusan) tersimpan dulu di HP saat sinyal sulit, lalu terkirim sendiri begitu jaringan membaik, tanpa tombol sinkronisasi manual dan walau aplikasi ditutup. Statusnya tampil sebagai "Menunggu sinyal".
- **Sinkronisasi Manual & Backup** — dukung impor/ekspor CSV & file backup `.json` untuk berbagi database antar HP Admin dan HP petugas.
- **Widget Transparan Interaktif** — ringkasan sisa tagihan (Rupiah), jumlah jatuh tempo hari ini & lewat tempo, daftar pengingat akun aktif yang bisa di-scroll, jadwal Rembug terdekat, serta ikon aksi cepat (Tambah Pengingat, Chat Tim, Rembug, Buka Aplikasi) yang bisa langsung diketuk tanpa membuka aplikasi lebih dulu.
- **Tampilan Baru Gaya Fintech (v2)** — warna utama hijau emerald, kartu putih bersih, ikon bulat lembut, dan **bottom navigation** (Beranda, Pengingat, Histori, Rembug/Anggota, Akun/Data) agar perpindahan menu lebih cepat.
- **Kalkulator Angsuran** — simulasi angsuran pinjaman dengan input Plafon, Margin (%/bulan), Tenor (bulan), **Periode dalam minggu** (preset 25/50/75/100 atau input manual), Simpanan Wajib, dan Simpan Lain. Rumus: **Total margin = Margin%/bulan × Tenor**, lalu **Angsuran/minggu = `(Plafon + Total Margin) ÷ Jumlah Periode (minggu) + Simpanan`**. Contoh: Plafon 5.000.000, margin 2%/bulan, tenor 6 bulan (total 12%) → (5.000.000 + 600.000) ÷ 25 minggu = Rp 224.000/minggu + simpanan. Dilengkapi rincian total margin, margin per bulan, pokok + margin, simpanan, pokok per minggu/bulan, dan total setoran. Input nominal otomatis memakai pemisah ribuan (mis. **5.000.000**).
- **Pemeriksaan Pembaruan & Riwayat Perubahan** — aplikasi memeriksa versi terbaru dari GitHub Releases **setiap kali dibuka**, menampilkan banner pembaruan di Beranda, dan menyediakan tombol **Riwayat Pembaruan** berisi log perubahan tiap versi (dapat dibaca offline).
- **Pesan Admin ke Semua Akun (khusus Admin)** — Admin dapat mengirim notifikasi ke semua akun di perangkat, baik **manual (langsung)** maupun **berkala** tiap 1–12 jam, untuk mengingatkan tagihan atau kunjungan.

## Cara Download APK dari GitHub
1. Push / simpan proyek ini ke repositori GitHub Anda (lewat tombol **GitHub** di AI Studio).
2. Buka repositori Anda di GitHub, lalu masuk ke tab **Actions**.
3. Pilih workflow **Build APK Aplikasi Kramat Inget** (jika belum berjalan otomatis, klik **Run workflow**).
4. Tunggu proses build selesai hingga berstatus centang hijau.
5. Klik hasil build tersebut, gulir ke bagian **Artifacts**, lalu unduh **`Aplikasi-Kramat-Inget-APK`**.
6. Ekstrak file `.zip`, pindahkan `app-debug.apk` ke HP Android, lalu install.

## Catatan Penggunaan Pertama di HP
- Pada halaman awal, tekan **Buat Akun** untuk membuat akun petugas lokal di HP.
- Akses pengelolaan database tersedia lewat tombol **Masuk Admin** menggunakan PIN khusus Admin.
- Buka tab **Data** (Admin) atau **Akun** (Umum) untuk mengaktifkan izin **Notifikasi** (serta izin **Tampil Full Layar** pada Android 14+ bila memilih gaya Full Layar), lalu coba lewat tombol tes notifikasi.
