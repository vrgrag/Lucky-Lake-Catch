import 'dart:ui' as ui;

import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

/// Decoded sprites shared by the canvas renderer and the widget tree, so an
/// image is only ever held in memory once.
class SpriteBank {
  SpriteBank._();

  static final Map<String, ui.Image> _images = <String, ui.Image>{};

  static ui.Image? get(String path) => _images[path];

  static bool get isReady => _images.isNotEmpty;

  static Future<void> load(String path) async {
    if (_images.containsKey(path)) return;
    try {
      final data = await rootBundle.load(path);
      final codec = await ui.instantiateImageCodec(data.buffer.asUint8List());
      final frame = await codec.getNextFrame();
      _images[path] = frame.image;
    } catch (error) {
      debugPrint('SpriteBank failed to load $path: $error');
    }
  }
}
