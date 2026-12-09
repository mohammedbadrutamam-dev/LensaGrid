import 'package:gal/gal.dart';

class PhotoStorage {
  Future<void> save(String photoPath) async {
    await Gal.putImage(photoPath, album: 'LensaGrid');
  }
}
