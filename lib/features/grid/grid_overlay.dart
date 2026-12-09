import 'package:material_ui/material_ui.dart';
import 'grid_template.dart';

class GridOverlay extends StatelessWidget {
  const GridOverlay({super.key, required this.template});
  final GridTemplate template;

  @override
  Widget build(BuildContext context) => IgnorePointer(
        child: CustomPaint(painter: _GridPainter(template), child: const SizedBox.expand()),
      );
}

class _GridPainter extends CustomPainter {
  const _GridPainter(this.template);
  final GridTemplate template;

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = Colors.white.withValues(alpha: 0.78)
      ..strokeWidth = 1.2
      ..style = PaintingStyle.stroke;
    final x1 = template == GridTemplate.thirds ? 1 / 3 : 0.382;
    final x2 = template == GridTemplate.thirds ? 2 / 3 : 0.618;
    for (final x in [x1, x2]) {
      canvas.drawLine(Offset(size.width * x, 0), Offset(size.width * x, size.height), paint);
    }
    for (final y in [x1, x2]) {
      canvas.drawLine(Offset(0, size.height * y), Offset(size.width, size.height * y), paint);
    }
  }

  @override
  bool shouldRepaint(covariant _GridPainter oldDelegate) => oldDelegate.template != template;
}

