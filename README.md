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

![Pesan notifikasi dan strip huruf](docs/pesan-dan-laci-preview.png)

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
- Jumlah notifikasi dalam bulatan di kiri nama aplikasi (beranda), dan di kanan bergaya daftar isi buku (laci)
- Pesan notifikasi terbaru versi singkat di sebelah kanan nama aplikasi di beranda; ketuk pesannya untuk langsung membuka percakapan itu
  (keduanya butuh izin Akses notifikasi; isinya hanya ditampilkan di layar, tidak disimpan atau dikirim)
- Baris "sedang berlangsung" di bawah cuaca: gelombang dot matrix + judul lagu, atau nama dan durasi saat telepon.
  Gelombang bisa mengikuti suara musik sungguhan (opsional, butuh izin mikrofon; tidak ada yang direkam).
  Saat telepon gelombangnya animasi, karena Android tidak mengizinkan aplikasi lain membaca suara panggilan.
- Laci aplikasi: nomor urut di kiri, tombol pengaturan di kanan atas, strip huruf A–Z di kanan untuk melompat, dan urutan A–Z, Z–A, paling sering dibuka, atau baru dipasang
- Mendukung profil kerja (aplikasi kerja ditandai "·kerja")

## Kunci layar dengan ketuk dua kali
Fitur ini memakai layanan Aksesibilitas yang hanya mengunci layar. Aktifkan di
Pengaturan HP → Aksesibilitas → "Huruf: kunci layar".
Di Android 13 ke atas, kalau tombolnya abu-abu: Info aplikasi Huruf → ⋮ → "Izinkan setelan terbatas".

## Build sendiri
```
./gradlew assembleRelease   # butuh Android SDK (compileSdk 35)
```
Hasilnya ada di `app/build/outputs/apk/release/`.
