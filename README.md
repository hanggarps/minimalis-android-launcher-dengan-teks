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
- Jumlah notifikasi kecil di samping nama aplikasi (butuh izin Akses notifikasi; hanya dihitung, isinya tidak disimpan)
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
