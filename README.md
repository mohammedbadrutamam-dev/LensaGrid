# PRD — LensaGrid

**Versi:** 1.0  
**Platform:** Android  
**Teknologi:** Flutter / Dart  
**Status:** APK debug berhasil dibangun; pengujian pada perangkat fisik masih perlu dilakukan.

## Ringkasan Produk

LensaGrid adalah aplikasi kamera Android yang membantu orang awam mengambil foto dengan komposisi lebih terarah. Aplikasi menampilkan panduan grid di atas preview kamera. Grid hanya membantu saat membidik dan tidak menjadi bagian dari foto yang disimpan.

## Masalah Pengguna

Pengguna pemula sering kesulitan menentukan posisi subjek dan membagi ruang dalam foto. Mereka membutuhkan panduan visual yang langsung terlihat saat membidik, tanpa harus memahami teori fotografi terlebih dahulu.

## Tujuan Produk

- Membantu pengguna mencoba komposisi dasar secara langsung.
- Membuat pemilihan panduan dan pengambilan foto mudah dipahami.
- Menyimpan foto hasil ke galeri tanpa garis panduan.

## Pengguna Sasaran

Pengguna Android pemula dalam fotografi yang ingin bantuan sederhana saat menyusun foto.

## Ruang Lingkup MVP

1. Meminta izin kamera.
2. Menampilkan preview kamera belakang.
3. Memilih panduan Grid.
4. Mengambil foto atau vid melalui tombol shutter.
5. Menyimpan foto atau vid ke album **LensaGrid** tanpa overlay grid.
6. Menampilkan pesan jika kamera atau penyimpanan mengalami kegagalan.

## Di Luar Cakupan MVP

Flash, countdown, kamera depan, zoom, exposure manual, perekaman video, filter/editor, akun pengguna, unggah cloud, onboarding, deteksi komposisi otomatis, dan template tambahan.

## Alur Pengguna Utama

Buka aplikasi → izinkan kamera → lihat preview → pilih grid → atur posisi subjek mengikuti panduan → tekan shutter → foto tersimpan di album LensaGrid tanpa garis grid.

## Kebutuhan Produk

| ID | Kebutuhan | Prioritas | Status |
|---|---|---|---|
| PR-01 | Aplikasi meminta izin kamera dan memberi pesan yang jelas jika izin ditolak. | Wajib | Implementasi tersedia; perlu uji perangkat |
| PR-02 | Preview kamera belakang tampil setelah kamera siap. | Wajib | Implementasi tersedia; perlu uji perangkat |
| PR-03 | Pengguna dapat memilih Rule of Thirds atau Golden Ratio. | Wajib | Implementasi tersedia; perlu uji visual |
| PR-04 | Pengguna dapat mengambil foto dengan tombol shutter. | Wajib | Implementasi tersedia; perlu uji perangkat |
| PR-05 | Foto disimpan ke album LensaGrid tanpa overlay grid. | Wajib | Implementasi tersedia; perlu verifikasi galeri |
| PR-06 | Aplikasi menangani kegagalan kamera dan penyimpanan tanpa crash. | Wajib | Penanganan dasar ada; perlu diuji dan disempurnakan |

## Prinsip Pengalaman Pengguna

- Preview menjadi area utama layar.
- Kontrol grid dan shutter mudah ditemukan.
- Nama template ditampilkan dengan jelas.
- Overlay tidak menghalangi sentuhan pada kontrol.
- Foto dan data pengguna tetap di perangkat; aplikasi tidak memerlukan akun atau koneksi internet.

## Kriteria Keberhasilan

MVP dianggap siap didemokan setelah:

1. APK debug dapat dibangun.
2. Izin dan preview kamera berhasil pada perangkat Android.
3. Kedua template tampil proporsional dan dapat diganti.
4. Foto berhasil diambil dan ditemukan di album LensaGrid.
5. Foto tersimpan tanpa garis overlay.
6. Penolakan izin atau kegagalan simpan tidak menutup aplikasi.

## Status Implementasi

Kode awal untuk kamera belakang, dua template grid, tombol shutter, dan penyimpanan album sudah tersedia. `flutter analyze` berhasil tanpa temuan dan APK debug berhasil dibangun di `build/app/outputs/flutter-apk/app-debug.apk`. Pengujian pada perangkat fisik—termasuk izin kamera, penyimpanan galeri, serta verifikasi foto tanpa overlay—belum dikonfirmasi.

## Batasan dan Asumsi

- Perangkat uji harus memiliki kamera belakang.
- Dukungan Android yang dinyatakan akan mengikuti versi yang benar-benar diuji.
- Kontrol kamera dapat berbeda antarperangkat; fitur tambahan tidak menjadi syarat MVP.
- Gradle wrapper menggunakan distribusi 9.6.0 yang tersedia pada lingkungan pengembangan proyek.

## To D0

No.	PIC	Kelompok role	Tugas
1.	PM	Fondasi Siapkan Gradle dan build debug APK.
2.	PM	Fungsi kamera	Cek izin, preview, pause/resume, dan shutter foto.
3.	Role 1	Grid	Tambahkan base template yang benar-benar tersedia di aplikasi pada saat download. misal Golden Ratio, triangle, dan sebagainya, kasih tempate grid sebanyak nya. pakai logic CustomPainter
4.	PM	Simpan foto	Pastikan foto masuk album LensaGrid tanpa garis panduan.
5.0	Role 1	Grid & template	Buat fitur tambah grid. Sertakan contoh foto untuk menambahkan grid (contoh foto adalah grid tanpa back round).
5.1	Role 1	Grid & template	Batasi overlay grid hanya di area CameraPreview.
5.2	Role 1	Grid & template	Buat alur tambah grid: pilih PNG dari galeri, beri nama, lihat pratinjau, lalu simpan sebagai template yang bisa dipilih, ditampilkan, atau disembunyikan.
6.	Role 1	Rasio / bingkai	Buat helper bingkai dan crop foto untuk rasio 1:1, 4:3, dan 16:9.
7.	Role 2	Countdown (logika)	Buat hitung 0/3/10 detik, batal, dan callback saat waktunya mengambil foto.
8.	Role 2	Kontrol kamera	Tambahkan flash, pencahayaan/exposure, dan zoom in/out beserta status jika perangkat tidak mendukung.
9.	Role 2	Rekam video	Tambahkan mulai/berhenti merekam dan simpan video ke galeri.
10.	Role 2	Pemilih media	Buat fungsi membuka pemilih foto/video Android dan mengembalikan media yang dipilih.
11.	Role 3	UI kamera	Rapikan tampilan layar kamera, status, tombol, dan pemilih grid.
12.	Role 3	UI Mode Foto / Video	Buat pilihan Foto atau Video dengan satu tombol shutter. Foto mengambil satu gambar; Video mulai lalu berhenti saat tombol ditekan lagi.
13.	Role 3	Tombol galeri	Tempatkan tombol galeri di samping shutter dan hubungkan ke callback pemilih media.
14.	Role 3	UI rasio & countdown	Buat pilihan rasio, angka countdown, tombol batal, dan indikator mode Foto/Video.
15.	Semua (PM koordinasi)	Integrasi & QA	Sambungkan grid, fungsi kamera/media, mode, UI, dan penyimpanan; cek alur foto serta video.
16.	PIC modul	Perbaikan bug	Perbaiki bug pada modul milik sendiri dan lakukan retest.
17.	PM	Dokumentasi & demo	Perbarui README, perangkat uji, checklist demo, dan bukti fitur.
18.	PM	Cek pembagian	Pastikan semua tugas punya PIC, bukti selesai, dan status terbaru sebelum demo.