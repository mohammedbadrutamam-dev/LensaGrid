# Modul LensaGrid

Aplikasi sekarang sudah memakai kamera Android dan menyimpan foto ke album LensaGrid.

- `features/camera/camera_screen.dart`: UI, izin/lifecycle, preview, pilihan template, capture dan feedback.
- `features/camera/camera_service.dart`: service kamera berbasis package `camera`; capture menghasilkan path foto.
- `features/grid/grid_template.dart`: template Rule of Thirds dan Golden Ratio.
- `features/grid/grid_overlay.dart`: overlay CustomPainter di atas preview; tidak ikut piksel foto.
- `features/storage/photo_storage.dart`: simpan berkas capture melalui package `gal`.

Dependensi `camera` dan `gal` tercatat di pubspec.yaml. Ganti atau kembangkan tiap modul lewat file pemiliknya; pertahankan interface `CameraService.capture() -> String path` dan `PhotoStorage.save(path)`.
