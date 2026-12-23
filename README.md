# Huruf — launcher Android minimalis, hanya teks

![Kucing dot matrix jalan-jalan](docs/kucing-jalan-jalan.gif)

Tidak ada ikon, widget, atau warna. Yang ada cuma jam, tanggal, dan nama aplikasi.

## Pasang
1. Unduh APK dari halaman **Releases**, salin ke HP, buka, lalu izinkan "pasang dari sumber tidak dikenal".
2. Buka Huruf, tekan lama di layar, pilih **Jadikan launcher utama**, lalu pilih Huruf.

Butuh Android 8.0 atau lebih baru. Kunci layar dengan ketuk dua kali butuh Android 9+.

## Cara pakai
| Gestur | Fungsi |
|---|---|
| Ketuk nama aplikasi | buka |
| Tekan lama nama aplikasi di beranda | ganti aplikasi, ganti nama, info, kosongkan |
| Geser ke atas | laci aplikasi dan pencarian |
| Geser ke bawah | panel notifikasi (bisa diganti ke laci aplikasi) |
| Geser kiri / kanan | buka aplikasi pilihanmu (misalnya Kamera dan Telepon) |
| Ketuk dua kali | kunci layar (opsional) |
| Tekan lama area kosong | pengaturan |
| Ketuk jam / tanggal | buka Alarm / Kalender |

Di laci aplikasi, tekan lama nama aplikasi untuk: ganti nama, sembunyikan, info aplikasi, copot.
Ketuk **⇅** di samping kotak pencarian untuk mengganti urutan.

![Beranda](docs/beranda-1.16-preview.png)

## Fitur
- Bagian atas bergaya kalender: tanggal + jam kecil di pojok, kalender bulan (hari ini dilingkari), bar baterai (bulat, kotak, atau hati) berukuran tetap; atau gaya jam besar
- 0–6 aplikasi di beranda
- Bar bawah berisi ikon garis minimalis satu warna (bawaan: Camera, Galeri, Setting, Claude, Maps, Firefox); tekan lama untuk ganti aplikasi, ikon, atau nama; bisa diganti ke mode teks
- Pencarian cepat. Aplikasi langsung terbuka kalau hasil tinggal satu. Bisa cari dengan huruf awal, misalnya "gm" untuk Google Maps.
- Ganti nama aplikasi dan sembunyikan aplikasi
- Tema gelap, terang, atau ikuti sistem
- Warna latar: 14 palet siap pakai atau warna kustom (slider rona/kepekatan/kecerahan atau kode hex); warna teks menyesuaikan otomatis
- 6 pilihan huruf, 4 ukuran teks, posisi kiri/tengah/kanan
- Baterai dan cuaca (Open-Meteo, tanpa izin lokasi, kota diketik manual)
- Status bar bisa disembunyikan
- Kucing dot matrix: mode "Jalan-jalan" (berkeliaran, memanjat dinding, melompat ke atas tulisan, jatuh, tidur) atau "Diam di bawah"
- Beranda: bulatan kosong di kiri nama aplikasi, berisi angka kalau ada notifikasi; laci: angka di kanan bergaya daftar isi buku
- Dua pesan notifikasi terakhir di bawah nama aplikasi di beranda; ketuk pesannya untuk langsung membuka percakapan itu
  (keduanya butuh izin Akses notifikasi; isinya hanya ditampilkan di layar, tidak disimpan atau dikirim)
- Baris "sedang berlangsung" di bawah cuaca: gelombang dot matrix acak, judul dan penyanyi, tombol ⏮ ⏯ ⏭.
  Tetap tampil saat lagu dijeda selama aplikasi musiknya masih aktif. Saat telepon: nama dan durasi.
- Dua burung pipit dot matrix (opsional) yang terbang, hinggap di atas nama aplikasi atau kalender, dan turun ke bawah.
- Laci aplikasi: nomor urut di kiri, tombol pengaturan di kanan atas, strip huruf A–Z di kanan untuk melompat, dan urutan A–Z, Z–A, paling sering dibuka, atau baru dipasang
- Mendukung profil kerja (aplikasi kerja ditandai "·kerja")

## Tab Finance

Ringkasan keuangan untuk dibaca cepat, di tab kedua beranda (ketuk blok **Home | Finance** di atas ikon bar bawah, atau geser kiri kalau geser kiri belum dipakai untuk aplikasi). Isinya surplus/defisit bulan ini, masuk, keluar dan jumlah job, grafik 12 bulan, jadwal job ke depan dengan sisa tagihan, saldo per akun dan per sumber dana, kategori, serta setoran tabungan. Ketuk **◐** untuk berganti antara mono dot matrix dan berwarna seperti dashboard aslinya.

![Tab Finance](docs/finance-1.17-preview.png)

Jadwal motret juga muncul di kalender beranda: tanggal yang ada job diberi titik kecil di bawahnya, dan bila diketuk tampil daftar job hari itu (jam, jenis, nama, lokasi, status bayar). Tab Finance punya deretan ikon bar bawahnya sendiri, misalnya untuk aplikasi bank atau dompet digital. Ketuk **+** untuk mengisi, tahan untuk mengganti aplikasi, ikon, atau nama.

Di paling bawah tab Finance ada **saran** otomatis dari angkamu sendiri, dihitung di HP: defisit atau rasio pengeluaran, pengeluaran dan kategori yang naik dibanding rata-rata 3 bulan, dana darurat (saldo dibanding pengeluaran bulanan), sisa tagihan yang perlu ditagih, bulan tanpa job, saldo minus, dan setoran tabungan.

Datanya diambil dari Google Sheets lewat skrip Apps Script milikmu sendiri ([`apps-script/Code.gs`](apps-script/Code.gs)). Skrip itu hanya membaca sheet, dan ringkasan hanya dikirim ke tautan yang membawa kunci rahasia. Langkah pemasangannya ada di bagian atas file itu. Isi ID sheet-mu di `FILES`, lalu tempel URL aplikasi web beserta `?k=kunci` di Pengaturan, bagian finance, Tautan Apps Script. Data terakhir disimpan di HP, jadi tab ini tetap terbaca tanpa sinyal, dan diperbarui otomatis bila sudah lebih dari 10 menit.

## Tab Games dan Media

Blok tab di atas bar bawah sekarang berisi **Home, Finance, Games, Media**. Tab yang aktif menampilkan ikon dan nama, tab lain cukup ikonnya. Geser kiri atau kanan untuk pindah tab. Setiap tab punya deretan ikon bar bawahnya sendiri.

- **Games**: daftar game yang terpasang (terdeteksi otomatis dari kategori Game) di dalam bingkai konsol genggam retro. D-pad atas/bawah memilih game, **A** membuka, **B** kembali ke Home, **START** menambah game, **SELECT** membuka menu game (hapus dari daftar, info aplikasi). Game juga bisa langsung diketuk.
- **Media**: pemutar musik bergaya retro yang mengendalikan aplikasi musik yang sedang aktif. Ada kaset dot matrix yang gulungannya berputar, layar dengan judul berjalan dan spektrum titik, bar posisi lagu (ketuk untuk melompat), serta tombol sebelumnya, putar/jeda, berikutnya. Kalau belum ada musik, tombol ▶ membuka aplikasi musik pilihanmu.

Tab Games dan Media bisa dimatikan di Pengaturan, bagian tab. Jumlah ikon bar bawah bisa diatur terpisah untuk setiap tab (Pengaturan, bagian tab, atau tahan ikon di bar lalu pilih **Jumlah ikon di bar ini**), jadi tidak perlu ada slot kosong.

Untuk aplikasi bank dan dompet digital ada **ikon kotak teks** (maks. 4 huruf, misalnya BCA, LIV, DANA). Teksnya diambil otomatis dari nama aplikasi dan bisa diganti sendiri. Pilihan ikon untuk bar bawah juga bertambah: Gmail, tabel (AppSheet/Sheets), catatan, kalender, WhatsApp, Instagram, YouTube, TikTok, bank, dompet digital, belanja, game, kaset, dan lainnya.

## Kunci layar dengan ketuk dua kali
Fitur ini memakai layanan Aksesibilitas yang hanya mengunci layar. Aktifkan di
Pengaturan HP → Aksesibilitas → "Huruf: kunci layar".
Di Android 13 ke atas, kalau tombolnya abu-abu: Info aplikasi Huruf → ⋮ → "Izinkan setelan terbatas".

## Build sendiri
```
./gradlew assembleRelease   # butuh Android SDK (compileSdk 35)
```
Hasilnya ada di `app/build/outputs/apk/release/`.
