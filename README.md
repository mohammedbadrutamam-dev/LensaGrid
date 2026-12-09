# LensaGrid

LensaGrid adalah aplikasi kamera Android native yang membantu pemula menyusun komposisi foto menggunakan panduan grid langsung di atas preview kamera.

## Teknologi

- Kotlin
- Jetpack Compose dan Material 3
- CameraX untuk preview, foto, video, flash/torch, zoom, dan exposure
- Android Photo Picker untuk memilih foto, video, atau PNG grid
- MediaStore untuk menyimpan foto ke `Pictures/LensaGrid` dan video ke `Movies/LensaGrid`
- Android Gradle Plugin 9.3.1 dan Gradle wrapper 9.6.0

## Fitur

- Preview kamera belakang dan permintaan izin kamera.
- Template Rule of Thirds, Golden Ratio, Golden Spiral, Triangle, dan Lingkaran Tengah.
- Grid kustom dari PNG transparan, lengkap dengan pratinjau, nama, simpan, pilih, dan hapus.
- Overlay grid dibatasi pada bingkai kamera dan tidak masuk ke foto maupun video.
- Rasio 4:3, 1:1, dan 16:9; foto dipotong ke rasio yang dipilih.
- Countdown Off, 3 detik, atau 10 detik dengan tombol batal.
- Flash/torch, zoom, dan kompensasi cahaya jika perangkat mendukungnya.
- Mode Foto dan Video memakai tombol shutter yang sama.
- Tombol galeri di samping shutter membuka pemilih foto/video Android, lalu menampilkan pratinjau foto atau pemutar video.
- Video direkam tanpa audio sehingga aplikasi tidak meminta izin mikrofon.

Contoh grid PNG transparan tiga lingkaran tersedia di `app/src/main/assets/grid_example_3_circles.png`. Untuk mengimpor contoh dari Photo Picker, salin PNG itu ke galeri perangkat terlebih dahulu.

## Menjalankan aplikasi

1. Buka folder repository ini di Android Studio.
2. Gunakan JDK 17 atau JBR Android Studio.
3. Tunggu Gradle Sync selesai.
4. Jalankan konfigurasi `app` pada emulator atau perangkat Android (API 26+).

Build APK debug dari terminal Windows:

```powershell
.\gradlew.bat assembleDebug
```

APK ada di `app/build/outputs/apk/debug/app-debug.apk`.

## Uji yang sudah dilakukan

- `assembleDebug` berhasil.
- APK terpasang dan berjalan di emulator Pixel_10.
- Izin kamera, preview, pemilihan template, dan batas overlay dalam orientasi portrait serta landscape diperiksa.
- Foto muncul di `Pictures/LensaGrid`; overlay grid tidak digabungkan ke hasil foto.
- Rekaman video berhasil dibuat dan muncul di `Movies/LensaGrid`.
- Photo Picker membuka koleksi media; PNG transparan berhasil dipilih, dipratinjau, disimpan, lalu tampil sebagai overlay. Tombol galeri foto/video juga menampilkan pratinjau media terpilih.
- Perangkat fisik belum diuji. Dukungan flash dan rentang zoom/exposure tetap mengikuti kemampuan perangkat.

## Struktur proyek

```text
app/src/main/kotlin/com/example/aplikasi_positioning_kamera/MainActivity.kt
app/src/main/assets/grid_example_3_circles.png
app/src/main/AndroidManifest.xml
app/build.gradle.kts
build.gradle.kts
settings.gradle.kts
gradle/wrapper/
```
