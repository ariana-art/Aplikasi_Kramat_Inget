package com.example.data.model

/**
 * Riwayat pembaruan aplikasi.
 *
 * Ditampilkan di layar Pengaturan agar petugas/admin tahu apa yang berubah
 * dibanding versi sebelumnya, tanpa perlu membuka GitHub Releases.
 */
data class ChangelogEntry(
    val version: String,
    val date: String,
    val title: String,
    val items: List<String>
)

object AppChangelog {

    val entries: List<ChangelogEntry> = listOf(
        ChangelogEntry(
            version = "3.15.1",
            date = "2 Jan 2027",
            title = "Skala tampilan 85%",
            items = listOf(
                "Skala tampilan aplikasi diubah menjadi 85% agar lebih banyak isi terlihat di layar. Berlaku di semua layar, termasuk Monitoring Pembiayaan, Si Kramat, dan Preview Cetak. Ukuran kertas PDF cetak tetap A4 seperti sebelumnya.",
                "Mode Lapangan tetap bekerja di atas skala ini, teksnya tetap 18% lebih besar dari ukuran biasa."
            )
        ),
        ChangelogEntry(
            version = "3.15.0",
            date = "2 Jan 2027",
            title = "Si Kramat lebih hidup",
            items = listOf(
                "Ruangan Si Kramat sekarang hidup: jendela berpemandangan matahari, awan, bukit, dan bintang sesuai waktu, ada karpet, jam dinding, dan kalender rembug. Bila belum memilih ruangan di toko, suasana mengikuti jam HP.",
                "Maskotnya lebih hidup: jalan kecil, melambai, menguap saat ngantuk, gelembung saat mandi, mangkuk saat makan, dan hati beterbangan saat disentuh atau naik level. Balon pesannya berganti mengikuti keadaan dan waktu.",
                "Ada misi harian dari kerja nyata dan perawatan dengan hadiah koin sekali per hari, plus koleksi lencana. Toko sekarang ada pratinjau gambar tiap barang, pakaian badan sarung, jaket petugas, dan baju koko yang tampil di maskot, serta mainan ruangan bola dan tanaman."
            )
        ),
        ChangelogEntry(
            version = "3.14.0",
            date = "2 Jan 2027",
            title = "Menu baru Si Kramat",
            items = listOf(
                "Ada menu Si Kramat di Beranda, maskot yang bisa dirawat seperti hewan peliharaan: kasih makan, mandikan, tidurkan, dan ajak main ketuk makanan.",
                "Koinnya dari kerja nyata, tagihan lunas dapat 10 koin dan report terkirim dapat 5 koin. Koin bisa dibelikan kopiah, warna badan, dan ruangan di toko Si Kramat.",
                "Status kenyang, kebersihan, energi, dan kesenangan tersimpan dan berkurang perlahan. Namanya bisa diganti, levelnya naik dari koin yang terkumpul."
            )
        ),
        ChangelogEntry(
            version = "3.13.2",
            date = "2 Jan 2027",
            title = "Tombol rekap mengambang bertumpuk",
            items = listOf(
                "Di Report Anggota, tombol Setelan Watermark dan Cetak PDF sekarang mengambang bertumpuk di kanan bawah, di atas tombol Ambil Foto. Selalu terlihat walau daftar digeser.",
                "Filter tanggal jadi kotak pendek, jumlah datanya menyatu di dalam kotak, tidak lagi memanjang selebar layar dengan jumlah terpisah.",
                "Pola yang sama dipakai di Rekap Transfer: filter pendek berisi jumlah dan total bukti, tombol Cetak PDF mengambang di atas Tambah Bukti."
            )
        ),
        ChangelogEntry(
            version = "3.13.1",
            date = "2 Jan 2027",
            title = "Perbaikan widget Kertas Terang yang kosong",
            items = listOf(
                "Gaya widget Kertas Terang yang kemarin tampil kosong dengan tulisan Tidak dapat menambahkan widget sekarang sudah diperbaiki dan bisa dipakai.",
                "Sesudah update, widget yang kosong akan tampil lagi sendiri. Kalau masih kosong, ganti gaya widget ke Hijau Kramat lalu kembali ke Kertas Terang di menu Akun, kelompok Tampilan & Data, baris Gaya Widget."
            )
        ),
        ChangelogEntry(
            version = "3.13.0",
            date = "2 Jan 2027",
            title = "Widget layar utama dua gaya bisa dipilih",
            items = listOf(
                "Widget kini punya dua gaya yang bisa dipilih di menu Akun, kelompok Tampilan & Data, baris Gaya Widget: Hijau Kramat dan Kertas Terang. Widget yang sudah terpasang langsung berubah, tidak perlu pasang ulang.",
                "Angka terbesar di widget sekarang jumlah tagihan lewat tempo, lengkap dengan yang paling lama lewat, jumlah hari ini, dan tagihan aktif. Ada tanggal hari ini di kepala widget.",
                "Daftar widget hanya menampilkan tagihan paling mendesak, yang lewat tempo dulu lalu yang jatuh tempo hari ini. Ketuk nama untuk membuka tagihannya.",
                "Tulisan Sisa Tagihan Rp 0 yang membingungkan dibuang. Total sisa hanya tampil kalau nominalnya memang ada. Latar widget sekarang solid, tidak tembus wallpaper, dan tombolnya berlabel Pengingat, Jadwal, dan Chat."
            )
        ),
        ChangelogEntry(
            version = "3.12.0",
            date = "2 Jan 2027",
            title = "Jam kirim pesan otomatis bisa diatur sendiri",
            items = listOf(
                "Di kartu Pesan Admin, tiap pesan otomatis sekarang punya setelan jam sendiri. Ketuk tombol Dikirim jam untuk mengubahnya.",
                "Bawaannya: hadits jam 05:30, adzan jam 11:45, sahur jam 03:30 khusus Ramadan, dan cek jatuh tempo jam 07:00. Masing-masing terkirim sekali sehari pada jamnya.",
                "Pesan otomatis hanya jalan kalau saklar Kirim berkala otomatis hidup. Interval jam sekarang khusus untuk isi pesan manual berkala."
            )
        ),
        ChangelogEntry(
            version = "3.11.1",
            date = "2 Jan 2027",
            title = "Nama kop cetak bisa diganti sendiri",
            items = listOf(
                "Di menu Akun, kelompok Tampilan & Data, ada pengaturan Nama Kop Cetak. Tulis nama resmi koperasi atau unit kalian, lalu simpan.",
                "Nama itu dipakai di kop semua tema cetak, Hijau Kramat, Buku Kas, Kartu, dan Arsip Biru, untuk Rekap Transfer dan Rekap Foto Anggota, di preview dan hasil PDF.",
                "Kalau nama dikosongkan, kop kembali ke Koperasi Kramat Inget. Nama panjang tampil membungkus, tidak terpotong."
            )
        ),
        ChangelogEntry(
            version = "3.11.0",
            date = "2 Jan 2027",
            title = "Preview cetak rekap dengan pilihan tema dan tanggal",
            items = listOf(
                "Tombol PDF / Cetak di Rekap Transfer dan tombol Cetak di Rekap Foto Anggota kini membuka preview dulu dengan data nyata sebelum dicetak.",
                "Ada 4 pilihan tema cetak: Hijau Kramat, Buku Kas, Kartu, dan Arsip Biru. Preview langsung berubah mengikuti tema, hasil PDF sama dengan preview.",
                "Tanggal cetak bisa dipilih satu tanggal saja, misalnya hanya tanggal 1, lewat pilihan Hari ini, Kemarin, atau Pilih tanggal.",
                "PDF rekap diperbaiki: nama desa, rembug, dan anggota tidak terpotong, foto tampil utuh dan lebih besar, nominal rata kanan, total jelas, ada tanggal cetak dan nomor halaman."
            )
        ),
        ChangelogEntry(
            version = "3.10.0",
            date = "2 Jan 2027",
            title = "Tema warna rekomendasi dan warna sendiri",
            items = listOf(
                "Pilih warna rekomendasi yang sudah terkurasi: Hijau Kramat, Biru Samudra, Coklat Tanah, Merah Bata, Ungu Anggur, dan Abu Grafit.",
                "Bisa juga pilih warna sendiri dengan penggeser warna, kejenuhan, dan kecerahan di Akun, bagian Tampilan.",
                "Apa pun warnanya, tampilan tetap solid tanpa gradasi dan glow, dan kontras teks dijaga otomatis agar tetap terbaca di luar ruangan."
            )
        ),
        ChangelogEntry(
            version = "3.9.1",
            date = "1 Jan 2027",
            title = "Perbaikan Beranda gelap dari screenshot petugas",
            items = listOf(
                "Kartu menu mode gelap dibuat lebih terang dari latar agar tidak terlihat hitam pekat.",
                "Kotak menu besar ditinggikan, keterangan Monitoring Pembiayaan tampil lagi dan tidak terpotong.",
                "Teks pencarian Beranda dipendekkan agar tidak terpotong."
            )
        ),
        ChangelogEntry(
            version = "3.9.0",
            date = "1 Jan 2027",
            title = "Tampilan baru Hijau Kramat, bersih dan terbaca",
            items = listOf(
                "Seluruh tampilan diseragamkan: hijau Kramat dan emas, kartu solid tanpa efek kaca dan glow, satu font Plus Jakarta.",
                "Pilihan tema disederhanakan jadi terang, gelap, atau ikut setelan HP. Semua petugas kini tampil sama.",
                "Teks lebih kontras untuk dibaca di luar ruangan, judul menu tidak terpotong, dan skala tampilan kembali 100% agar tombol dan teks tidak menyusut.",
                "Susunan menu, data, dan sinkron semi-online tidak berubah."
            )
        ),
        ChangelogEntry(
            version = "3.8.1",
            date = "1 Jan 2027",
            title = "Keyboard angka untuk nominal",
            items = listOf(
                "Semua field nominal (transfer, tagihan, kalkulator, plafon monitoring) langsung membuka keyboard angka."
            )
        ),
        ChangelogEntry(
            version = "3.8.0",
            date = "1 Jan 2027",
            title = "Pesan otomatis hadits, adzan, sahur, jatuh tempo",
            items = listOf(
                "Di Pesan Admin ada tombol ON/OFF masing-masing: kata pengingat hadits, pengingat adzan, pengingat sahur (Ramadan), dan cek pengingat jatuh tempo. Bisa diaktifkan semua sekaligus mengikuti interval pengiriman."
            )
        ),
        ChangelogEntry(
            version = "3.7.0",
            date = "1 Jan 2027",
            title = "Rembug di menu & skala 80%",
            items = listOf(
                "Rembug pindah dari navbar ke menu beranda: Histori, Anggota, Rembug, Kalkulator kini 4 sejajar.",
                "Tombol Beranda di form Monitoring lebih kecil, dan skala tampilan aplikasi menjadi 80% agar lebih luas."
            )
        ),
        ChangelogEntry(
            version = "3.6.0",
            date = "1 Jan 2027",
            title = "Monitoring di atas & tampilan lebih luas",
            items = listOf(
                "Monitoring Pembiayaan naik ke kotak besar atas beranda (2x2 rapi bersama Foto Rekap, Tambah Pengingat, Rekap Transfer).",
                "Form Monitoring kini layar penuh tanpa navbar bawah, dengan tombol Beranda di atas.",
                "Tampilan aplikasi dibuat lebih luas (skala 92%) agar tidak terasa besar-besar."
            )
        ),
        ChangelogEntry(
            version = "3.5.1",
            date = "1 Jan 2027",
            title = "Perbaikan menu Monitoring",
            items = listOf(
                "Navbar bawah kini bisa diklik lagi saat membuka Monitoring Pembiayaan.",
                "Menu Monitoring diganti nama Monitoring Pembiayaan dengan logo baru, dan Rekap Transfer dipindah ke kotak besar bagian atas beranda."
            )
        ),
        ChangelogEntry(
            version = "3.5.0",
            date = "1 Jan 2027",
            title = "Monitoring Pembiayaan versi penuh",
            items = listOf(
                "Menu Monitoring kini sama persis aplikasi aslinya: formulir lengkap, foto dokumentasi, tanda tangan digital, arsip, dan PDF & Cetak (ekspor, bagikan, impor)."
            )
        ),
        ChangelogEntry(
            version = "3.4.0",
            date = "1 Jan 2027",
            title = "Menu Monitoring Pembiayaan",
            items = listOf(
                "Menu baru Monitoring di beranda: form data anggota, kunjungan, hasil monitoring, dokumentasi, arsip lokal, dan kirim WA.",
                "Diadaptasi dari repo Monitoring_Pemb."
            )
        ),
        ChangelogEntry(
            version = "3.3.0",
            date = "1 Jan 2027",
            title = "FAB tengah, filter lipat, Mode Lapangan",
            items = listOf(
                "Tombol + kini di tengah navbar, filter rekap bisa dilipat, nominal form tampil berkelompok ribuan.",
                "Mode Lapangan di Akun: teks 18% lebih besar untuk dipakai di bawah matahari."
            )
        ),
        ChangelogEntry(
            version = "3.2.0",
            date = "1 Jan 2027",
            title = "Jadwal lewat tempo ditandai",
            items = listOf(
                "Kelompok tanggal yang sudah lewat di Jadwal kini berwarna merah dengan tanda LEWAT TEMPO agar langsung terlihat."
            )
        ),
        ChangelogEntry(
            version = "3.1.0",
            date = "1 Jan 2027",
            title = "Update 11 layar",
            items = listOf(
                "Report: tombol Cetak tidak dobel lagi. Anggota: desa terakhir dibuka diingat. Kalkulator: tombol Kirim ke WA.",
                "Chat pesan cepat dan Akun rapi dari v3.0 tetap ada. Lanjutan: FAB tengah, filter dilipat, jadwal urgensi, Mode Lapangan."
            )
        ),
        ChangelogEntry(
            version = "3.0.0",
            date = "1 Jan 2027",
            title = "Kramat Inget v3.0",
            items = listOf(
                "Awal versi 3: chat tim punya pesan cepat sekali ketuk, judul dobel di Akun dihilangkan, dan fondasi identitas Hijau Kramat.",
                "Tahap berikutnya: jadwal per urgensi, pembayaran sebagian, rencana kerja harian, dashboard capaian, dan Mode Lapangan."
            )
        ),
        ChangelogEntry(
            version = "2.40.1",
            date = "1 Jan 2027",
            title = "Menu beranda tidak dobel",
            items = listOf(
                "Kotak menu Akses Cepat yang fungsinya sama dengan navbar bawah (Jadwal, Rembug, Chat, Akun) disembunyikan agar beranda lebih ringkas."
            )
        ),
        ChangelogEntry(
            version = "2.40.0",
            date = "1 Jan 2027",
            title = "Pengaturan rasio foto",
            items = listOf(
                "Rasio foto hasil akhir bisa dipilih di Atur Watermark & Ukuran Foto: Penuh, 3:4, 4:3, 1:1, atau 16:9 (bawaan 3:4).",
                "Preview foto tidak lagi terpotong; foto dipotong tengah mengikuti rasio pilihan sebelum watermark ditempel."
            )
        ),
        ChangelogEntry(
            version = "2.39.2",
            date = "1 Jan 2027",
            title = "Tombol Preview foto report",
            items = listOf(
                "Tombol Preview di form report membuka hasil foto ber-watermark layar penuh, dengan pilihan Foto Ulang bila hasilnya kurang bagus."
            )
        ),
        ChangelogEntry(
            version = "2.39.1",
            date = "1 Jan 2027",
            title = "Tampilan kamera lebih rapih",
            items = listOf(
                "Pratinjau watermark di kamera kini berupa kartu di atas tombol jepret, tidak lagi bertumpuk dengan teks petunjuk.",
                "Teks petunjuk watermark menjadi pill kecil di bawah tombol jepret."
            )
        ),
        ChangelogEntry(
            version = "2.39.0",
            date = "1 Jan 2027",
            title = "Tema watermark baru",
            items = listOf(
                "Pilihan tema watermark: Kartu Kaca (baru), Klasik, Hijau Kramat, Terang Bersih, Emas Elegan, dan Minimal Garis.",
                "Tata letak watermark lebih rapih: kartu membulat dengan garis aksen, label Waktu/Koordinat/Alamat sejajar dan tidak menempel, font terbaca jelas."
            )
        ),
        ChangelogEntry(
            version = "2.38.3",
            date = "1 Jan 2027",
            title = "Histori anggota sesuai input",
            items = listOf(
                "Pencocokan histori diperketat: utamakan ID anggota, dan cocok nama hanya bila desa dan rembug juga sama, agar data anggota bernama sama di tempat lain tidak tercampur.",
                "Tanda ada data dan histori penagihan, kunjungan, serta transfer kini sesuai data yang diinput semua petugas untuk anggota tersebut."
            )
        ),
        ChangelogEntry(
            version = "2.38.2",
            date = "1 Jan 2027",
            title = "Beranda lebih ringkas",
            items = listOf(
                "Keterangan Rembug terdekat di beranda dihilangkan.",
                "Tulisan keterangan pada menu kotak besar tidak lagi terpotong."
            )
        ),
        ChangelogEntry(
            version = "2.38.1",
            date = "1 Jan 2027",
            title = "Perbaikan menu bertumpuk",
            items = listOf(
                "Menu kotak besar dan Akses Cepat di beranda tidak lagi bertumpuk."
            )
        ),
        ChangelogEntry(
            version = "2.38.0",
            date = "1 Jan 2027",
            title = "Histori lengkap & 2 menu besar",
            items = listOf(
                "Nama anggota yang ada datanya ditandai titik kuning, dari input semua petugas yang tersinkron.",
                "Histori anggota kini mencatat semuanya: penagihan, kunjungan/report foto, dan bukti transfer, lengkap dengan nominal, keterangan, dan petugasnya.",
                "Beranda punya 2 menu kotak besar khusus: Foto Rekap Anggota dan Tambah Pengingat."
            )
        ),
        ChangelogEntry(
            version = "2.37.0",
            date = "1 Jan 2027",
            title = "Tanda ada data & histori lengkap",
            items = listOf(
                "Desa dan rembug yang anggotanya punya data tagih/histori kini ditandai titik kuning dan jumlah anggota yang ada datanya.",
                "Histori per anggota mencantumkan nominal, keterangan, dan petugas yang menginput, dari data semua petugas yang tersinkron."
            )
        ),
        ChangelogEntry(
            version = "2.36.0",
            date = "1 Jan 2027",
            title = "Beranda gaya referensi pastel",
            items = listOf(
                "Beranda mengikuti gaya referensi: mode terang, Akses Cepat 3 kolom kartu pastel dengan ikon lingkaran terisi, label, keterangan data hidup, dan chevron.",
                "Tema bisa diganti lagi di Setelan bila ingin gelap."
            )
        ),
        ChangelogEntry(
            version = "2.35.0",
            date = "1 Jan 2027",
            title = "Anggota: Desa - Rembug - Anggota",
            items = listOf(
                "Menu Anggota kini hanya menampilkan hierarki Desa, lalu Rembug, lalu Anggota. Ketuk desa untuk membuka rembugnya, ketuk rembug untuk melihat anggotanya, ketuk anggota untuk histori.",
                "Form Tambah Anggota Cepat disembunyikan di balik tombol agar daftar bersih."
            )
        ),
        ChangelogEntry(
            version = "2.34.0",
            date = "1 Jan 2027",
            title = "Menu beranda ikon bulat",
            items = listOf(
                "Semua menu di beranda kini tampil sebagai ikon bulat medium 4 kolom dengan label dan data hidup di bawahnya, tidak ada lagi kartu besar dan chip terpisah."
            )
        ),
        ChangelogEntry(
            version = "2.33.0",
            date = "1 Jan 2027",
            title = "Menu Anggota & profil histori",
            items = listOf(
                "Menu Anggota kini muncul juga untuk petugas di beranda.",
                "Ketuk anggota untuk membuka profil lengkap persis mockup: kepala hijau, tombol WA Anggota / Buat Pengingat / Edit, statistik jadwal-selesai-lewat tempo, kartu tagihan aktif, dan riwayat tagih & kunjungan per anggota."
            )
        ),
        ChangelogEntry(
            version = "2.32.0",
            date = "1 Jan 2027",
            title = "Layar dalam persis mockup",
            items = listOf(
                "Jadwal dikelompokkan Lewat Tempo / Jatuh Tempo Hari Ini / Berikutnya.",
                "Form Report Anggota: indikator langkah 1-6 dan chip Hasil Kunjungan (Janji bayar, Sudah bayar, Tidak di rumah, Titip keluarga).",
                "Profil anggota dan setelan berkelompok dari versi sebelumnya tetap dipertahankan."
            )
        ),
        ChangelogEntry(
            version = "2.31.0",
            date = "1 Jan 2027",
            title = "Tampilan persis mockup Hijau Kramat",
            items = listOf(
                "Identitas visual baru diterapkan: kartu sapaan hijau-emas, sapaan berwarna emas, font Plus Jakarta.",
                "Kartu menu beranda setinggi mockup dengan data hidup (lewat tempo, transfer hari ini, report hari ini) di bagian bawah kartu.",
                "Tema dan font tetap bisa diganti lagi di Setelan sesudah update ini."
            )
        ),
        ChangelogEntry(
            version = "2.30.0",
            date = "1 Jan 2027",
            title = "Desain baru tahap 3: setelan & profil anggota",
            items = listOf(
                "Setelan kini berkelompok: Tampilan, Foto & Watermark, Data & Sinkronisasi, Akun & Keamanan.",
                "Ketuk kartu anggota untuk membuka profilnya: tagihan aktif, lewat tempo, riwayat selesai, dan tombol Buat Pengingat."
            )
        ),
        ChangelogEntry(
            version = "2.29.0",
            date = "1 Jan 2027",
            title = "Desain baru tahap 2: Jadwal gabungan",
            items = listOf(
                "Pengingat dan Histori kini satu layar Jadwal dengan tab Aktif / Selesai di atasnya, untuk admin maupun petugas."
            )
        ),
        ChangelogEntry(
            version = "2.28.0",
            date = "1 Jan 2027",
            title = "Desain baru tahap 1: beranda & navigasi",
            items = listOf(
                "Kartu menu beranda kini berisi data hidup: jumlah lewat tempo, nominal transfer masuk hari ini, dan jumlah report hari ini.",
                "Chip menu lain membungkus ke baris berikutnya, tidak terpotong di kanan.",
                "Navigasi bawah baru: Beranda, Jadwal, Rembug, Chat/Anggota, Akun/Data. Histori tetap bisa dibuka dari chip di beranda."
            )
        ),
        ChangelogEntry(
            version = "2.27.0",
            date = "31 Des 2026",
            title = "Ucapan hari besar di beranda",
            items = listOf(
                "Sapaan di beranda kini mengikuti hari besar Indonesia: Selamat Tahun Baru, Natal, Idul Fitri, Idul Adha, Nyepi, Waisak, Imlek, Paskah, Kemerdekaan, dan lainnya — termasuk malam pergantian tahun."
            )
        ),
        ChangelogEntry(
            version = "2.26.0",
            date = "31 Des 2026",
            title = "Tema watermark & pratinjau lebih jelas",
            items = listOf(
                "Pratinjau watermark kini tampil penuh dan jelas (tidak lagi terpotong), dengan foto contoh seperti pemandangan asli.",
                "Tema watermark baru: Klasik, Hijau Kramat, Terang, Emas, dan Minimal — pilih di Setelan Watermark, pratinjau langsung berubah.",
                "Opsi Pakai logo aplikasi untuk menjadikan logo Kramat Inget sebagai logo watermark tanpa pilih file."
            )
        ),
        ChangelogEntry(
            version = "2.25.0",
            date = "31 Des 2026",
            title = "Jam janji pada report anggota",
            items = listOf(
                "Form report anggota kini bisa memilih jam janji selain tanggal, jadi jadwal tagih yang dibuat otomatis tepat pada jam yang disepakati dengan anggota (bawaan pukul 08.00)."
            )
        ),
        ChangelogEntry(
            version = "2.24.0",
            date = "31 Des 2026",
            title = "Beranda baru: lebih hidup, ikon minimalis",
            items = listOf(
                "Kartu sapaan kini menampilkan status sinkronisasi (data menunggu sinyal) dan progres kerjaan hari ini lengkap dengan target nominal.",
                "Kartu Rembug terdekat dengan kalender kecil dan hitung mundur hari pertemuan.",
                "Menu utama 2x2 untuk fitur tersering dipakai dengan badge antrean kirim; menu lain menjadi chip ringkas.",
                "Ikon beranda diganti garis minimalis satu warna, tanpa lingkaran berwarna.",
                "Jadwal dikelompokkan Lewat Tempo / Hari Ini / Berikutnya, navigasi bawah tampil juga di beranda, dan tombol tambah kuning tidak lagi menutupi kartu."
            )
        ),
        ChangelogEntry(
            version = "2.23.0",
            date = "31 Des 2026",
            title = "Tampilan rekap baru: ringkasan, tab Saya/Tim, pencarian & filter",
            items = listOf(
                "Rekap Bukti Transfer dan Report Anggota kini dibuka dengan kartu ringkasan: capaian hari ini, 7 hari terakhir, total data, dan jumlah yang menunggu sinyal.",
                "Tab Saya / Tim / Semua memisahkan data sendiri dan upload petugas lain tanpa daftar tanggal dobel.",
                "Pencarian nama anggota/rembug/desa/petugas dan filter status (Terkirim, Menunggu sinyal, Lokal saja); report anggota juga bisa difilter per desa.",
                "Judul tanggal menampilkan subtotal nominal bukti transfer dan keterangan antrean report hari itu.",
                "Chip status sinkronisasi yang jelas di setiap baris data, lengkap dengan nama petugas."
            )
        ),
        ChangelogEntry(
            version = "2.22.0",
            date = "31 Des 2026",
            title = "Semi-online: antrean kirim otomatis saat sinyal membaik",
            items = listOf(
                "Semua input (jadwal tagihan/kunjungan, chat tim, rembug, anggota, bukti transfer, dan report foto) tersimpan dulu di HP, lalu terkirim sendiri begitu jaringan tersedia — tanpa menekan tombol sinkronisasi dan walau aplikasi ditutup.",
                "Bukti transfer dan report anggota kini masuk antrean unggah otomatis; foto dikompresi sebelum dikirim agar hemat kuota di sinyal lemah.",
                "Penghapusan data saat offline juga diantrekan, sehingga data tidak muncul lagi setelah sinkronisasi berikutnya.",
                "Status data yang belum terkirim tampil sebagai 'Menunggu sinyal', dan jumlah antrean terlihat pada menu sinkronisasi.",
                "Kirim ulang memakai ID yang sama sehingga tidak membuat baris atau file foto dobel di spreadsheet/Drive."
            )
        ),
        ChangelogEntry(
            version = "2.20.1",
            date = "29 Des 2026",
            title = "Perbesar foto bukti transfer PDF & format kertas F4",
            items = listOf(
                "Ukuran halaman PDF Rekap Bukti Transfer kini menggunakan format F4 / Folio (215 × 330 mm).",
                "Foto bukti diperbesar signifikan (tinggi baris 200 pt landscape / 190 pt portrait, lebar kolom 240 pt / 175 pt) agar jelas terbaca saat dicetak.",
                "Resolusi decode foto ditingkatkan mengikuti sisi terbesar kotak foto sehingga tetap tajam saat diprint.",
                "Teks pada baris tabel diratakan di tengah secara vertikal sejajar dengan foto, dan dialog Print otomatis memilih kertas F4 sesuai orientasi."
            )
        ),
        ChangelogEntry(
            version = "2.20.0",
            date = "29 Des 2026",
            title = "Notifikasi pengingat 15 menit sebelum jam tempo",
            items = listOf(
                "Semua pengingat (Tagihan, Kunjungan, Rembug harian/mingguan, dan Ringkasan Harian) kini otomatis mengirim notifikasi awal 15 menit sebelum jam tempo yang ditentukan.",
                "Judul notifikasi awal menampilkan '15 Menit Lagi' agar mudah dibedakan dari notifikasi tepat waktu.",
                "ID notifikasi awal dipisahkan sehingga tidak menimpa notifikasi utama dan jadwal Rembug tetap berjalan normal.",
                "Membatalkan atau menandai selesai suatu pengingat otomatis membatalkan notifikasi 15 menit sebelumnya."
            )
        ),
        ChangelogEntry(
            version = "2.19.0",
            date = "28 Des 2026",
            title = "Print PDF otomatis sertakan semua petugas",
            items = listOf(
                "Print PDF / Cetak pada Report Anggota dan Rekap Bukti Transfer kini langsung menyertakan inputan dari semua petugas (data lokal + spreadsheet).",
                "Saat dialog cetak dibuka, data petugas lain otomatis disinkronkan dan tetap mengikuti filter tanggal.",
                "Foto inputan petugas lain dari Google Drive ikut dimuat otomatis ke dalam PDF dengan pengaman memori (downscale & RGB_565).",
                "Rekap Bukti Transfer PDF kini menampilkan nama petugas di bawah nama anggota.",
                "Tersedia pilihan toggle 'Sertakan inputan semua petugas' (aktif otomatis), rincian jumlah data lokal + petugas lain, serta indikator proses saat membuat PDF."
            )
        ),
        ChangelogEntry(
            version = "2.18.1",
            date = "28 Des 2026",
            title = "Perbaikan crash rekap foto & kompatibilitas semua HP",
            items = listOf(
                "Perbaikan aplikasi keluar sendiri (force close) saat ada report anggota atau bukti transfer dari petugas lain di tanggal yang sama.",
                "Pratinjau foto report petugas lain kini bisa dibuka langsung di dalam aplikasi lengkap dengan detail, link Google Maps, tombol Bagikan, dan Buka di Browser/Drive.",
                "Fallback URL Google Drive otomatis (thumbnail, lh3, dan uc view) agar foto tampil stabil di lebih banyak jenis HP dan jaringan.",
                "Konfigurasi gambar lintas perangkat (non-hardware bitmap, batas cache, dan batas decode) agar tidak crash di HP RAM kecil atau Android versi lama.",
                "Pengaman memori (fallback RGB_565 & downsample logo) saat membuat watermark serta perbaikan pembersihan kamera."
            )
        ),
        ChangelogEntry(
            version = "2.18.0",
            date = "27 Des 2026",
            title = "Kamera watermark langsung & daftar per tanggal",
            items = listOf(
                "Kamera dalam aplikasi: watermark (logo, jam, koordinat, alamat, rembug, footer) sudah tampil langsung di layar kamera sebelum foto diambil.",
                "Ukuran watermark bisa diubah langsung dari layar kamera: Kecil, Normal, Besar, atau Ekstra.",
                "Setelan ukuran foto (Kecil/Sedang/Besar/Maksimal) dipakai saat menyimpan foto report agar file tidak terlalu besar.",
                "Tombol Atur Watermark & Ukuran Foto pada form report membuka setelan posisi, logo, keterangan, ukuran watermark, dan ukuran foto.",
                "Pratinjau hasil akhir foto ber-watermark langsung di form report sebelum disimpan.",
                "Kamera bawaan HP tetap tersedia sebagai cadangan lewat tombol Pakai kamera bawaan HP.",
                "Semua daftar data kini dikelompokkan per tanggal (tertutup secara default): Report Anggota, Data Anggota, daftar anggota Rembug, Pengingat, Histori Tagih, dan Bukti Transfer.",
                "Nama anggota tidak langsung terlihat saat layar dibuka; ketuk tanggal untuk membuka datanya. Saat mencari, hasil tetap tampil langsung."
            )
        ),
        ChangelogEntry(
            version = "2.17.0",
            date = "27 Des 2026",
            title = "Setelan watermark & cetak laporan report anggota",
            items = listOf(
                "Menu Report Anggota kini punya tombol Watermark untuk mengatur posisi (bawah, atas, atau sudut kiri/kanan), logo, dan keterangan yang ditampilkan.",
                "Posisi watermark: Bawah, Atas, Kiri Bawah, Kanan Bawah, Kiri Atas, dan Kanan Atas.",
                "Tombol bubble Cetak (ikon printer) di kanan bawah untuk membuat PDF dan mencetak laporan.",
                "Filter tanggal Semua tanggal / Dari tanggal pada daftar report dan pilihan tanggal saat mencetak laporan.",
                "PDF laporan memuat foto ber-watermark, nama, kode, rembug/desa, waktu, koordinat, alamat, link Google Maps, keterangan, dan petugas."
            )
        ),
        ChangelogEntry(
            version = "2.16.0",
            date = "27 Des 2026",
            title = "Report Anggota: lokasi jadi link Maps & share lengkap",
            items = listOf(
                "Koordinat dan alamat pada detail Report Anggota kini bisa diketuk untuk langsung membuka Google Maps.",
                "Ada tombol Buka di Google Maps pada detail report.",
                "Saat report dibagikan, teksnya lengkap: nama, kode, rembug, desa, waktu, koordinat, alamat, keterangan, dan petugas.",
                "Link Google Maps ikut terkirim di teks share sehingga penerima bisa langsung membuka lokasi.",
                "Foto yang dibagikan tetap hasil watermark (waktu, koordinat, alamat, dan logo)."
            )
        ),
        ChangelogEntry(
            version = "2.15.0",
            date = "27 Des 2026",
            title = "Logo aplikasi baru",
            items = listOf(
                "Logo aplikasi diperbarui ke desain baru BMI KI (KRAMAT INGET) dengan badge hijau dan aksen oranye-emas.",
                "Ikon launcher adaptif, ikon bulat, dan semua resolusi mipmap sudah mengikuti logo baru.",
                "Pratinjau pilihan ikon di Setelan ikut menampilkan logo baru."
            )
        ),
        ChangelogEntry(
            version = "2.14.0",
            date = "27 Des 2026",
            title = "Tema Full Glass & pilihan gaya tampilan",
            items = listOf(
                "Tampilan baru Full Glass: latar ambient berwarna dengan glow lembut, kartu kaca buram, top bar, navigasi bawah, chat, dialog, dan bottom sheet transparan.",
                "Pilihan gaya tema di Setelan: Full Glass (default) atau Klasik 3D.",
                "Penyesuaian kontras teks dan kilau kaca untuk mode terang maupun gelap di semua palet warna.",
                "Kalkulator angsuran kini mengikuti status terang/gelap tema aktif secara akurat."
            )
        ),
        ChangelogEntry(
            version = "2.13.0",
            date = "26 Des 2026",
            title = "Rekap bukti transfer &amp; report antar petugas",
            items = listOf(
                "Rekap Bukti Transfer kini menampilkan unggahan petugas lain langsung dari spreadsheet.",
                "Report Anggota juga menampilkan report petugas lain beserta fotonya.",
                "Data dari petugas lain ditandai terpisah dan bisa dibuka fotonya di Google Drive.",
                "Tombol Muat ulang untuk menyegarkan data tanpa keluar layar."
            )
        ),
        ChangelogEntry(
            version = "2.12.0",
            date = "26 Des 2026",
            title = "Report Anggota masuk Drive + janji jadi jadwal",
            items = listOf(
                "Foto report diunggah ke Google Drive pada folder yang sama dengan Bukti Transfer (sheet DATA REPORT ANGGOTA).",
                "Form report kini memilih Desa, Rembug, dan Anggota, plus kolom Keterangan.",
                "Ada pilihan Janji: tanggal janji otomatis dibuatkan jadwal Tagihan atau Kunjungan.",
                "Tombol Tambah Bukti dan Ambil Foto dipindah menjadi tombol bubble di kanan bawah.",
                "Status unggahan terlihat di daftar (ikon awan) dan bisa diunggah ulang dari detail report."
            )
        ),
        ChangelogEntry(
            version = "2.11.0",
            date = "26 Des 2026",
            title = "Report Anggota: foto ber-watermark otomatis",
            items = listOf(
                "Menu baru Report Anggota di Beranda untuk memotret anggota sebagai bukti kunjungan.",
                "Watermark ditanam langsung ke foto: nama anggota, rembug & desa, jam, koordinat GPS, dan alamat.",
                "Lokasi dan waktu terisi otomatis dari HP saat foto diambil (izin lokasi diperlukan).",
                "Admin dapat mengatur watermark di tab Data: logo custom, format jam, koordinat, alamat, rembug, dan teks footer.",
                "Report tersimpan di HP dan bisa dibagikan lewat tombol Bagikan."
            )
        ),
        ChangelogEntry(
            version = "2.10.0",
            date = "26 Des 2026",
            title = "Form bukti transfer bertahap & navigasi glass",
            items = listOf(
                "Nominal transfer dan foto bukti sekarang wajib diisi; ada tanda * dan pesan kesalahan bila kosong.",
                "Form Bukti Transfer Baru kembali memakai gaya bertahap (1-8) yang bisa digeser seperti form pengingat.",
                "Navigasi bawah kini mengambang bergaya kaca (glass) dengan sudut membulat dan bayangan halus.",
                "Keterangan rembug petugas di kotak info Beranda dihapus; hanya rembug terdekat & jadwal berikutnya yang tampil."
            )
        ),
        ChangelogEntry(
            version = "2.9.0",
            date = "26 Des 2026",
            title = "Beranda lebih rapi + background kotak dari Admin",
            items = listOf(
                "Animasi hamster dihapus dari kartu sapaan.",
                "Info Rembug terdekat dipindah ke dalam kotak sapaan agar hemat ruang, teks tetap berjalan.",
                "Keterangan petugas rembug dihapus supaya tidak dobel informasinya.",
                "Sapaan kini bergaya \"Selamat Malam dunia tipu-tipu\".",
                "Admin dapat memilih background kotak Beranda (12 pilihan) dan semua akun di HP ini ikut berubah."
            )
        ),
        ChangelogEntry(
            version = "2.8.0",
            date = "26 Des 2026",
            title = "5 tema combo warna baru",
            items = listOf(
                "Mocha Cream (terang), Digital Lavender (terang), Acid Lime (gelap), Molten Amber (gelap), dan Velvet Orchid (gelap).",
                "Setiap tema memakai palet lengkap: latar, permukaan kartu, teks, dan warna aksen.",
                "Memilih tema combo otomatis menyesuaikan mode terang/gelap sesuai desainnya."
            )
        ),
        ChangelogEntry(
            version = "2.7.0",
            date = "26 Des 2026",
            title = "Animasi hamster di kartu sapaan",
            items = listOf(
                "Kartu sapaan Beranda kini menampilkan animasi hamster berlari di roda (port Compose dari loader Uiverse).",
                "Roda berputar, badan naik-turun, telinga bergoyang, mata berkedip, dan ekor bergerak halus.",
                "Digambar langsung dengan Canvas sehingga ringan, tanpa WebView."
            )
        ),
        ChangelogEntry(
            version = "2.6.0",
            date = "26 Des 2026",
            title = "Logo baru & pilihan ikon",
            items = listOf(
                "Logo baru BMI KI.",
                "Pilihan ikon aplikasi di setelan (termasuk gaya klasik)."
            )
        ),
        ChangelogEntry(
            version = "2.5.0",
            date = "26 Des 2026",
            title = "Detail rekap bukti transfer",
            items = listOf(
                "Detail rekap per anggota lengkap dengan foto (memakai Coil).",
                "Pagination pada daftar rekap."
            )
        ),
        ChangelogEntry(
            version = "2.4.1",
            date = "26 Des 2026",
            title = "Perbaikan navigasi",
            items = listOf(
                "Bottom navigation disembunyikan di Beranda dan layar khusus agar tidak menutupi konten."
            )
        ),
        ChangelogEntry(
            version = "2.3.0",
            date = "25 Des 2026",
            title = "PDF & cetak rekap bukti transfer",
            items = listOf(
                "Perbaikan: tombol kembali/beranda kini berfungsi dari Kalkulator dan Bukti Transfer.",
                "Rekap bukti transfer bisa dibuat PDF atau langsung dicetak.",
                "Format PDF dapat diatur: judul header, subjudul, catatan kaki, orientasi, serta kolom desa/rembug.",
                "Tabel PDF memuat Desa, Rembug, Nama Anggota, Nominal, dan foto bukti; mengikuti filter tanggal."
            )
        ),
        ChangelogEntry(
            version = "2.2.0",
            date = "25 Des 2026",
            title = "Rekap Bukti Transfer anggota",
            items = listOf(
                "Menu baru: catat bukti transfer dengan Desa, Rembug, Anggota, Tanggal Transaksi, Tanggal Transfer, dan foto.",
                "Foto diambil dari kamera atau galeri, disimpan offline di HP.",
                "Rekap transfer bisa difilter per tanggal transaksi.",
                "Foto diunggah ke Google Drive, lalu link-nya dicatat otomatis di sheet DATA BUKTI TRANSFER."
            )
        ),
        ChangelogEntry(
            version = "2.1.0",
            date = "25 Des 2026",
            title = "Pilihan font, tombol cek update, info rembug berjalan",
            items = listOf(
                "5 pilihan font: Plus Jakarta, Outfit, JetBrains Mono, Sistem Sans, dan Sistem Serif.",
                "Tombol Cek Pembaruan di Beranda (ikon di kartu sambutan) dengan penanda kuning saat ada versi baru.",
                "Pemeriksaan pembaruan kini juga berjalan setiap aplikasi kembali aktif, bukan hanya saat dibuka.",
                "Kartu info Rembug terdekat di Beranda memakai teks berjalan agar nama, desa, jadwal, dan petugas terbaca penuh."
            )
        ),
        ChangelogEntry(
            version = "2.0.0",
            date = "25 Des 2026",
            title = "Tampilan baru gaya fintech",
            items = listOf(
                "Warna utama jadi hijau emerald dengan latar putih bersih dan kartu ringan.",
                "Bottom navigation di layar utama: Beranda, Pengingat, Histori, Rembug/Anggota, dan Akun/Data.",
                "Menu Beranda memakai ikon bulat lembut dengan label tebal agar lebih mudah dipindai."
            )
        ),
        ChangelogEntry(
            version = "1.5.0",
            date = "25 Des 2026",
            title = "Cek pembaruan saat dibuka & Pesan Admin",
            items = listOf(
                "Aplikasi memeriksa versi terbaru setiap kali dibuka (bukan lagi tiap 6 jam).",
                "Banner pembaruan tampil di Beranda dan tombol \"Riwayat Pembaruan\" menampilkan log perubahan tiap versi.",
                "Setelan khusus Admin: kirim pesan notifikasi ke semua akun, manual atau berkala (tiap 1–12 jam)."
            )
        ),
        ChangelogEntry(
            version = "1.4.1",
            date = "25 Des 2026",
            title = "Pemisah ribuan pada Kalkulator",
            items = listOf(
                "Input Plafon, Simpanan Wajib, dan Simpan Lain otomatis memakai titik ribuan (mis. 5.000.000).",
                "Angka nol di depan otomatis dibuang sehingga nominal lebih rapi."
            )
        ),
        ChangelogEntry(
            version = "1.4.0",
            date = "25 Des 2026",
            title = "Koreksi rumus Kalkulator Angsuran",
            items = listOf(
                "Total margin = margin per bulan × tenor (mis. 2% × 6 bulan = 12%).",
                "Angsuran per minggu = (Plafon + Margin) ÷ Jumlah Periode (minggu) + Simpanan.",
                "Rincian baru: total margin, margin per bulan, pokok + margin."
            )
        ),
        ChangelogEntry(
            version = "1.3.1",
            date = "25 Des 2026",
            title = "Periode kalkulator dalam minggu",
            items = listOf(
                "Periode angsuran dihitung dalam minggu (preset 25/50/75/100 atau manual).",
                "Rincian pokok per minggu dan setoran lengkap per minggu."
            )
        ),
        ChangelogEntry(
            version = "1.3.0",
            date = "25 Des 2026",
            title = "Menu Kalkulator Angsuran",
            items = listOf(
                "Menu baru di Beranda untuk simulasi angsuran pinjaman.",
                "Input plafon, margin, tenor, periode, simpanan wajib, dan simpan lain."
            )
        ),
        ChangelogEntry(
            version = "1.2.0",
            date = "25 Des 2026",
            title = "Widget transparan interaktif",
            items = listOf(
                "Tema widget transparan (glass) dengan teks dan ikon yang lebih jelas.",
                "Ringkasan sisa tagihan (Rupiah) + jumlah hari ini & lewat tempo.",
                "Ikon aksi cepat: Tambah Pengingat, Chat Tim, Rembug, Buka Aplikasi.",
                "Mengetuk baris pengingat langsung membuka detail tagihannya."
            )
        ),
        ChangelogEntry(
            version = "1.1.5",
            date = "21 Des 2026",
            title = "Perbaikan tema & penyimpanan pengaturan",
            items = listOf(
                "Mode gelap otomatis mengikuti sistem sebagai bawaan.",
                "Perbaikan pemulihan pengaturan aplikasi setelah pembaruan."
            )
        ),
        ChangelogEntry(
            version = "1.1.4",
            date = "Des 2026",
            title = "Perbaikan sinkronisasi jadwal",
            items = listOf(
                "Waktu jadwal dari database online dibaca dengan tepat.",
                "Animasi konfirmasi data tersimpan untuk tagihan, anggota, dan rembug."
            )
        ),
        ChangelogEntry(
            version = "1.1.0",
            date = "Des 2026",
            title = "Rembug & filter multi",
            items = listOf(
                "Jam pertemuan rembug dan opsi jadwal setiap hari.",
                "Filter lebih dari satu rembug untuk akun petugas.",
                "Pemeriksaan pembaruan + update langsung dari aplikasi."
            )
        ),
        ChangelogEntry(
            version = "1.0.0",
            date = "Des 2026",
            title = "Rilis awal",
            items = listOf(
                "Data bawaan 17 desa, 152 rembug, dan 4.110 anggota.",
                "Pengingat tagihan & kunjungan dengan notifikasi singkat, lengkap, dan layar penuh.",
                "Widget ringkasan, sinkronisasi Google Sheets, backup JSON/CSV.",
                "Chat Tim dan notifikasi FCM antar petugas."
            )
        )
    )

    /** Entri versi yang sedang terpasang, jika ada di daftar. */
    fun entryFor(versionName: String): ChangelogEntry? {
        val target = versionName.trim().removePrefix("v").removePrefix("V")
        return entries.firstOrNull { it.version == target }
    }
}