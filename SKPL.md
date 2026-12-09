# SKPL — LensaGrid

**Versi:** 3.0  
**Platform:** Android  
**Teknologi:** Flutter / Dart  
**Status:** Implementasi awal tersedia; build APK dan uji perangkat belum dikonfirmasi.

## 1. Tujuan

LensaGrid membantu pengguna pemula menyusun foto dengan menampilkan panduan komposisi di atas preview kamera.

## 2. Ruang Lingkup MVP

Alur sasaran: pengguna memberi izin kamera, melihat preview belakang, memilih Rule of Thirds atau Golden Ratio, mengambil foto, dan menyimpan hasil ke album LensaGrid tanpa garis grid.

Di luar MVP: flash, timer, kamera depan, zoom, exposure, editor/review internal, berbagi, onboarding, akun, layanan internet, dan template lain.

## 3. Status Proyek Saat Ini

Kode awal tersedia untuk preview kamera belakang, pilihan dua grid, pengambilan foto, dan penyimpanan ke album LensaGrid. Dependensi `camera` dan `gal` sudah tercantum. `flutter analyze` terakhir berhasil tanpa temuan. Build APK dan uji kamera/galeri pada perangkat Android belum selesai atau belum dikonfirmasi; karena itu fungsi runtime belum dinyatakan tervalidasi.

## 4. Pengguna dan Lingkungan

Pengguna sasaran adalah pemula fotografi. Aplikasi berjalan di ponsel Android yang memiliki kamera. Foto diproses lokal dan aplikasi tidak memerlukan server.

## 5. Kebutuhan Fungsional

| ID | Kebutuhan | Kriteria penerimaan | Status |
|---|---|---|---|
| FR-01 | Meminta akses kamera dan memberi respons saat izin ditolak. | Pengguna melihat preview setelah izin; penolakan menampilkan pesan dan aplikasi tidak crash. | Implementasi ada; uji perangkat pending |
| FR-02 | Menampilkan preview kamera belakang. | Tampilan kamera terlihat dan tetap berfungsi saat layar aktif. | Implementasi ada; uji perangkat pending |
| FR-03 | Memilih Rule of Thirds atau Golden Ratio. | Grid pilihan terlihat proporsional di atas preview dan dapat diganti. | Implementasi ada; uji visual pending |
| FR-04 | Mengambil satu foto melalui tombol shutter. | Satu aksi shutter menghasilkan satu foto. | Implementasi ada; uji perangkat pending |
| FR-05 | Menyimpan foto ke album LensaGrid tanpa overlay. | Foto muncul di galeri dan piksel hasil tidak berisi garis grid. | Implementasi ada; verifikasi pending |
| FR-06 | Menangani kegagalan kamera dan penyimpanan. | Pesan mudah dimengerti; aplikasi tidak berhenti mendadak. | Implementasi parsial; perlu uji dan perbaikan |

## 6. Kebutuhan Nonfungsional

- **Kegunaan:** tombol grid dan shutter mudah ditemukan.
- **Keandalan:** kegagalan izin, kamera, atau penyimpanan tidak boleh membuat aplikasi crash.
- **Privasi:** foto tidak diunggah; izin diminta hanya untuk kebutuhan aplikasi.
- **Kompatibilitas:** uji pada perangkat Android yang tersedia; jangan mengklaim versi yang belum diuji.

## 7. Struktur Modul

| Modul | Lokasi | Tanggung jawab |
|---|---|---|
| Aplikasi dan layar kamera | `lib/main.dart`, `lib/features/camera/camera_screen.dart` | Tema, preview, pemilihan grid, shutter, status dan pesan. |
| Kamera | `lib/features/camera/camera_service.dart` | Inisialisasi kamera belakang, capture, dispose/lifecycle. |
| Grid | `lib/features/grid/` | Enum template dan painter overlay; grid tidak masuk ke foto hasil. |
| Penyimpanan | `lib/features/storage/photo_storage.dart` | Menyimpan path foto ke album LensaGrid. |

## 8. Pembagian Tugas Mandiri

Setiap anggota memiliki satu modul utama yang dapat diperiksa atau dikembangkan terpisah. Gunakan mock/berkas contoh bila modul kamera atau modul lain belum siap. Integrasi akhir dilakukan setelah tiap modul memiliki hasil mandiri.

| Anggota | Kepemilikan | Hasil mandiri |
|---|---|---|
| Kamu — PM | Integrasi aplikasi, build, koordinasi, catatan keputusan dan demo. | Aplikasi terpadu, checklist status, build/demo setelah toolchain tersedia. |
| Teman 1 | Kamera dan izin. | Preview/capture dapat diuji pada layar kamera sederhana; laporan izin dan lifecycle. |
| Teman 2 | Grid dan tampilan komposisi. | Dua template diuji pada placeholder berbagai ukuran/orientasi. |
| Teman 3 | Penyimpanan dan verifikasi hasil. | Foto contoh/capture dapat disimpan; bukti hasil bersih dan langkah uji galeri. |

## 9. Kriteria Lulus

1. Build debug APK selesai.
2. Pada perangkat Android, izin dan preview kamera berfungsi.
3. Kedua template dapat dipilih dan tampil proporsional.
4. Foto dapat diambil dan tersimpan pada album LensaGrid tanpa garis grid.
5. Penolakan izin serta kegagalan kamera/simpan tidak menutup aplikasi.

## 10. Batasan dan Catatan

- Versi Android yang benar-benar didukung ditetapkan berdasarkan perangkat yang diuji.
- Gradle wrapper saat ini diarahkan ke Gradle 9.6.0 yang telah tersedia di mesin pengembangan; build tetap harus dikonfirmasi.
- Kontrol kamera tambahan sengaja tidak masuk ruang lingkup versi ini.
