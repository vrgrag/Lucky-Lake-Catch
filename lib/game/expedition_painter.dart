import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/material.dart';

import '../core/sprite_bank.dart';
import '../core/theme.dart';
import 'expedition_controller.dart';

/// Renders the water, the drifting props and the boat on a single canvas.
class ExpeditionPainter extends CustomPainter {
  ExpeditionPainter({
    required this.controller,
    required this.quality,
  }) : super(repaint: controller);

  final ExpeditionController controller;
  final int quality;

  static const double boatAnchor = 0.72;

  @override
  void paint(Canvas canvas, Size size) {
    controller.laneWidth = size.width;
    final shake = controller.shake;
    canvas.save();
    if (shake > 0) {
      final wobble = math.sin(controller.elapsed * 60) * shake;
      canvas.translate(wobble, math.cos(controller.elapsed * 47) * shake * 0.6);
    }

    _paintWater(canvas, size);
    _paintEntities(canvas, size);
    _paintBoat(canvas, size);
    if (controller.stormLight > 0) {
      canvas.drawRect(
        Offset.zero & size,
        Paint()..color = Colors.white.withValues(alpha: controller.stormLight * 0.35),
      );
    }
    canvas.restore();

    _paintVignette(canvas, size);
  }

  void _paintWater(Canvas canvas, Size size) {
    final image = SpriteBank.get(controller.zone.background);
    if (image == null) {
      canvas.drawRect(Offset.zero & size, Paint()..color = Palette.ocean);
    } else {
      final scale = size.width / image.width;
      final tileHeight = image.height * scale;
      final offset =
          (controller.distance * ExpeditionController.pixelsPerMeter) % tileHeight;
      final paint = Paint()..filterQuality = FilterQuality.low;
      for (var y = -tileHeight + offset; y < size.height; y += tileHeight) {
        canvas.drawImageRect(
          image,
          Rect.fromLTWH(0, 0, image.width.toDouble(), image.height.toDouble()),
          Rect.fromLTWH(0, y, size.width, tileHeight),
          paint,
        );
      }
    }

    canvas.drawRect(Offset.zero & size, Paint()..color = controller.zone.tint);

    if (quality > 0) {
      _paintCaustics(canvas, size);
    }
  }

  void _paintCaustics(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = Colors.white.withValues(alpha: 0.07)
      ..style = PaintingStyle.stroke
      ..strokeWidth = 2.5
      ..strokeCap = StrokeCap.round;
    final time = controller.elapsed;
    final count = quality > 1 ? 7 : 4;
    for (var i = 0; i < count; i++) {
      final progress = (time * 0.06 + i / count) % 1.0;
      final y = progress * size.height;
      final path = Path()..moveTo(0, y);
      for (var x = 0.0; x <= size.width; x += size.width / 6) {
        path.lineTo(x, y + math.sin((x / size.width * 4) + time * 1.4 + i) * 9);
      }
      canvas.drawPath(path, paint);
    }
  }

  void _paintEntities(Canvas canvas, Size size) {
    final anchorY = size.height * boatAnchor;
    final visible = <_Drawable>[];

    for (final entity in controller.entities) {
      if (entity.consumed && entity.hitFlash <= 0) continue;
      final screenY = anchorY -
          (entity.worldY - controller.distance) * ExpeditionController.pixelsPerMeter;
      if (screenY < -160 || screenY > size.height + 160) continue;
      visible.add(_Drawable(entity, screenY));
    }
    visible.sort((a, b) => a.screenY.compareTo(b.screenY));

    for (final drawable in visible) {
      final entity = drawable.entity;
      final image = SpriteBank.get(entity.sprite);
      if (image == null) continue;

      final depthScale = 0.78 + (drawable.screenY / size.height).clamp(0.0, 1.2) * 0.28;
      final bob = switch (entity.kind) {
        EntityKind.fishingSpot => math.sin(entity.phase * 3.4) * 4,
        EntityKind.buoy => math.sin(entity.phase * 2.1) * 3,
        EntityKind.coin ||
        EntityKind.pearl ||
        EntityKind.artifact =>
          math.sin(entity.phase * 2.6) * 5,
        _ => 0.0,
      };

      final width = entity.size * depthScale;
      final height = width * image.height / image.width;
      final centre = Offset(entity.x * size.width, drawable.screenY + bob);

      if (entity.kind == EntityKind.whirlpool) {
        _drawGlow(canvas, centre, width * 0.62, const Color(0x3341E0FF));
      } else if (entity.kind == EntityKind.chest ||
          entity.kind == EntityKind.artifact ||
          entity.kind == EntityKind.pearl) {
        _drawGlow(canvas, centre, width * 0.7, const Color(0x40FFD976));
      } else if (entity.kind == EntityKind.fishingSpot) {
        _drawRipple(canvas, centre, width * 0.9, entity.phase);
      }

      canvas.save();
      canvas.translate(centre.dx, centre.dy);
      if (entity.kind == EntityKind.whirlpool) {
        canvas.rotate(entity.phase * 1.4);
      } else if (entity.kind == EntityKind.predator) {
        canvas.rotate(math.sin(entity.phase * 1.6) * 0.08);
      }
      final opacity = entity.consumed ? entity.hitFlash.clamp(0.0, 1.0) : 1.0;
      final paint = Paint()
        ..filterQuality = FilterQuality.medium
        ..color = Colors.white.withValues(alpha: opacity);
      canvas.drawImageRect(
        image,
        Rect.fromLTWH(0, 0, image.width.toDouble(), image.height.toDouble()),
        Rect.fromCenter(center: Offset.zero, width: width, height: height),
        paint,
      );
      canvas.restore();
    }
  }

  void _drawGlow(Canvas canvas, Offset centre, double radius, Color color) {
    canvas.drawCircle(
      centre,
      radius,
      Paint()
        ..shader = RadialGradient(
          colors: [color, color.withValues(alpha: 0)],
        ).createShader(Rect.fromCircle(center: centre, radius: radius)),
    );
  }

  void _drawRipple(Canvas canvas, Offset centre, double radius, double phase) {
    for (var i = 0; i < 2; i++) {
      final t = ((phase * 0.7) + i * 0.5) % 1.0;
      canvas.drawCircle(
        centre,
        radius * (0.4 + t * 0.7),
        Paint()
          ..style = PaintingStyle.stroke
          ..strokeWidth = 2
          ..color = Colors.white.withValues(alpha: (1 - t) * 0.45),
      );
    }
  }

  void _paintBoat(Canvas canvas, Size size) {
    final image = SpriteBank.get(controller.boatSprite);
    final centre = Offset(controller.boatX * size.width, size.height * boatAnchor);

    _paintWake(canvas, size, centre);

    if (image == null) return;
    const width = 104.0;
    final height = width * image.height / image.width;

    canvas.save();
    canvas.translate(centre.dx, centre.dy);
    canvas.rotate(controller.boatTilt * 0.35);
    canvas.drawImageRect(
      image,
      Rect.fromLTWH(0, 0, image.width.toDouble(), image.height.toDouble()),
      Rect.fromCenter(center: Offset.zero, width: width, height: height),
      Paint()..filterQuality = FilterQuality.medium,
    );
    canvas.restore();

    if (controller.hullRatio < 0.35) {
      _drawGlow(canvas, centre, 70, const Color(0x33FF4A3D));
    }
  }

  void _paintWake(Canvas canvas, Size size, Offset centre) {
    final paint = Paint()
      ..color = Colors.white.withValues(alpha: 0.20)
      ..style = PaintingStyle.fill;
    final path = Path()
      ..moveTo(centre.dx - 22, centre.dy + 28)
      ..quadraticBezierTo(
        centre.dx - 40 - controller.boatTilt * 20,
        centre.dy + 130,
        centre.dx - 6,
        centre.dy + 190,
      )
      ..lineTo(centre.dx + 6, centre.dy + 190)
      ..quadraticBezierTo(
        centre.dx + 40 - controller.boatTilt * 20,
        centre.dy + 130,
        centre.dx + 22,
        centre.dy + 28,
      )
      ..close();
    canvas.drawPath(path, paint);

    final foam = Paint()..color = Colors.white.withValues(alpha: 0.5);
    for (var i = 0; i < 5; i++) {
      final t = ((controller.elapsed * 1.6) + i * 0.2) % 1.0;
      canvas.drawCircle(
        Offset(
          centre.dx + math.sin(t * 8 + i) * 14,
          centre.dy + 34 + t * 150,
        ),
        (1 - t) * 5 + 1,
        foam..color = Colors.white.withValues(alpha: (1 - t) * 0.45),
      );
    }
  }

  void _paintVignette(Canvas canvas, Size size) {
    canvas.drawRect(
      Offset.zero & size,
      Paint()
        ..shader = const RadialGradient(
          radius: 0.95,
          colors: [Color(0x00000000), Color(0x66001424)],
        ).createShader(Offset.zero & size),
    );
  }

  @override
  bool shouldRepaint(covariant ExpeditionPainter oldDelegate) => true;
}

class _Drawable {
  _Drawable(this.entity, this.screenY);

  final WorldEntity entity;
  final double screenY;
}

/// Small helper so screens can render bank sprites without the image cache.
class SpriteImage extends StatelessWidget {
  const SpriteImage({
    super.key,
    required this.path,
    this.width,
    this.height,
    this.fit = BoxFit.contain,
    this.opacity = 1.0,
    this.color,
  });

  final String path;
  final double? width;
  final double? height;
  final BoxFit fit;
  final double opacity;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    final ui.Image? image = SpriteBank.get(path);
    if (image == null) {
      return SizedBox(width: width, height: height);
    }
    return RawImage(
      image: image,
      width: width,
      height: height,
      fit: fit,
      opacity: AlwaysStoppedAnimation<double>(opacity),
      color: color,
      colorBlendMode: color == null ? null : BlendMode.srcIn,
      filterQuality: FilterQuality.medium,
    );
  }
}
