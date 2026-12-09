import 'package:material_ui/material_ui.dart';
import 'features/camera/camera_screen.dart';

void main() => runApp(const MyApp());

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) => MaterialApp(
        title: 'LensaGrid',
        debugShowCheckedModeBanner: false,
        theme: ThemeData(colorSchemeSeed: const Color(0xFFE8A83E), useMaterial3: true),
        home: const CameraScreen(),
      );
}


