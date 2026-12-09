import 'package:camera/camera.dart';

/// Camera module. UI owns lifecycle and renders [controller].
class CameraService {
  CameraController? _controller;
  Future<void>? _initialization;
  int _generation = 0;

  CameraController? get controller => _controller;
  bool get isInitialized => _controller?.value.isInitialized ?? false;

  Future<void> initialize() async {
    final pending = _initialization;
    if (pending != null) await pending;

    final generation = ++_generation;
    final previous = _controller;
    _controller = null;
    await previous?.dispose();
    if (generation != _generation) return;

    final cameras = await availableCameras();
    if (generation != _generation) return;
    if (cameras.isEmpty) {
      throw CameraException('no_camera', 'Kamera tidak ditemukan.');
    }
    final backCamera = cameras.firstWhere(
      (camera) => camera.lensDirection == CameraLensDirection.back,
      orElse: () => cameras.first,
    );
    final controller = CameraController(
      backCamera,
      ResolutionPreset.high,
      enableAudio: false,
      imageFormatGroup: ImageFormatGroup.jpeg,
    );
    final initialization = controller.initialize();
    _initialization = initialization;
    try {
      await initialization;
      if (generation != _generation) {
        await controller.dispose();
        return;
      }
      _controller = controller;
    } catch (_) {
      await controller.dispose();
      rethrow;
    } finally {
      if (identical(_initialization, initialization)) _initialization = null;
    }
  }

  Future<String> capture() async {
    final controller = _controller;
    if (controller == null || !controller.value.isInitialized) {
      throw CameraException('camera_not_ready', 'Kamera belum siap.');
    }
    final image = await controller.takePicture();
    return image.path;
  }

  Future<void> dispose() async {
    _generation++;
    final controller = _controller;
    _controller = null;
    await controller?.dispose();
  }
}
