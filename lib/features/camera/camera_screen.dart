import 'dart:async';

import 'package:camera/camera.dart';
import 'package:material_ui/material_ui.dart';

import '../grid/grid_overlay.dart';
import '../grid/grid_template.dart';
import '../storage/photo_storage.dart';
import 'camera_service.dart';

class CameraScreen extends StatefulWidget {
  const CameraScreen({super.key});
  @override
  State<CameraScreen> createState() => _CameraScreenState();
}

class _CameraScreenState extends State<CameraScreen>
    with WidgetsBindingObserver {
  final CameraService _camera = CameraService();
  final PhotoStorage _storage = PhotoStorage();
  GridTemplate _template = GridTemplate.thirds;
  bool _loading = true;
  bool _takingPhoto = false;
  bool _cameraActive = true;
  bool _initializing = false;
  bool _initializeAgain = false;
  String? _cameraError;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _initializeCamera();
  }

  Future<void> _initializeCamera() async {
    if (!mounted || !_cameraActive) return;
    if (_initializing) {
      _initializeAgain = true;
      return;
    }

    _initializing = true;
    setState(() {
      _loading = true;
      _cameraError = null;
    });
    try {
      await _camera.initialize();
    } on CameraException catch (e) {
      _cameraError = _friendlyCameraError(e);
    } catch (_) {
      _cameraError =
          'Kamera tidak dapat dibuka. Periksa izin kamera lalu coba lagi.';
    } finally {
      _initializing = false;
      if (mounted) setState(() => _loading = false);
      final shouldRetry =
          _initializeAgain && _cameraActive && _cameraError == null;
      _initializeAgain = false;
      if (shouldRetry) _initializeCamera();
    }
  }

  String _friendlyCameraError(CameraException e) => switch (e.code) {
    'CameraAccessDenied' || 'CameraAccessDeniedWithoutPrompt' =>
      'Izin kamera ditolak. Aktifkan izin kamera di Pengaturan aplikasi.',
    'no_camera' => e.description ?? 'Kamera tidak ditemukan.',
    _ => e.description ?? 'Kamera gagal dibuka. Coba lagi.',
  };

  void _showMessage(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(context)
        .showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.inactive ||
        state == AppLifecycleState.paused) {
      _cameraActive = false;
      unawaited(_camera.dispose());
    } else if (state == AppLifecycleState.resumed) {
      final shouldInitialize = !_cameraActive;
      _cameraActive = true;
      if (shouldInitialize) _initializeCamera();
    }
  }

  Future<void> _takePhoto() async {
    if (_takingPhoto || !_camera.isInitialized) return;
    setState(() => _takingPhoto = true);
    try {
      final path = await _camera.capture();
      await _storage.save(path);
      _showMessage('Foto tersimpan di galeri.');
    } on CameraException catch (e) {
      _showMessage(_friendlyCameraError(e));
    } catch (e) {
      _showMessage('Foto gagal disimpan: $e');
    } finally {
      if (mounted) setState(() => _takingPhoto = false);
    }
  }

  void _chooseGrid() => showModalBottomSheet<void>(
    context: context,
    builder: (context) => SafeArea(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          const ListTile(title: Text('Pilih panduan komposisi')),
          for (final item in GridTemplate.values)
            ListTile(
              title: Text(item.label),
              trailing: item == _template ? const Icon(Icons.check) : null,
              onTap: () {
                setState(() => _template = item);
                Navigator.pop(context);
              },
            ),
        ],
      ),
    ),
  );

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    _camera.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final controller = _camera.controller;
    return Scaffold(
      backgroundColor: const Color(0xFF171717),
      body: SafeArea(
        child: Stack(
          children: [
            Positioned.fill(
              child: _loading
                  ? const Center(child: CircularProgressIndicator())
                  : _cameraError != null
                  ? Center(
                      child: SingleChildScrollView(
                        padding: const EdgeInsets.all(24),
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            const Icon(
                              Icons.no_photography,
                              color: Colors.white70,
                              size: 48,
                            ),
                            const SizedBox(height: 12),
                            Text(
                              _cameraError!,
                              textAlign: TextAlign.center,
                              style: const TextStyle(color: Colors.white),
                            ),
                            const SizedBox(height: 16),
                            FilledButton.icon(
                              onPressed: _initializeCamera,
                              icon: const Icon(Icons.refresh),
                              label: const Text('Coba lagi'),
                            ),
                          ],
                        ),
                      ),
                    )
                  : controller != null && controller.value.isInitialized
                  ? Center(
                      child: AspectRatio(
                        aspectRatio: controller.value.aspectRatio,
                        child: CameraPreview(controller),
                      ),
                    )
                  : const Center(
                      child: Text(
                        'Kamera belum siap',
                        style: TextStyle(color: Colors.white),
                      ),
                    ),
            ),
            if (!_loading && _cameraError == null)
              Positioned.fill(child: GridOverlay(template: _template)),
            Positioned(
              top: 12,
              left: 16,
              right: 16,
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  const Text(
                    'LENSA GRID',
                    style: TextStyle(
                      color: Colors.white,
                      fontWeight: FontWeight.bold,
                      letterSpacing: 2,
                    ),
                  ),
                  IconButton(
                    onPressed: _chooseGrid,
                    icon: const Icon(Icons.grid_4x4, color: Colors.white),
                    tooltip: 'Pilih grid',
                  ),
                ],
              ),
            ),
            Positioned(
              left: 20,
              right: 20,
              bottom: 24,
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(
                    _template.label,
                    style: const TextStyle(color: Colors.white70),
                  ),
                  const SizedBox(height: 12),
                  IconButton.filled(
                    onPressed: _takingPhoto || !_camera.isInitialized
                        ? null
                        : _takePhoto,
                    icon: _takingPhoto
                        ? const SizedBox(
                            width: 24,
                            height: 24,
                            child: CircularProgressIndicator(strokeWidth: 2),
                          )
                        : const Icon(Icons.camera_alt),
                    iconSize: 30,
                    tooltip: 'Ambil foto',
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}
