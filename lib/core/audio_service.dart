import 'package:audioplayers/audioplayers.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

import 'game_assets.dart';

/// Plays the bundled sound effects and the ambient loop.
///
/// Every call is guarded: a device that refuses to open an audio track must
/// never take the game down with it.
class AudioService {
  AudioService._();

  static final AudioService instance = AudioService._();

  static const int _poolSize = 4;

  final List<AudioPlayer> _pool = <AudioPlayer>[];
  AudioPlayer? _ambientPlayer;
  int _cursor = 0;
  bool _initialised = false;
  String? _ambientSource;

  bool soundEnabled = true;
  bool musicEnabled = true;
  bool vibrationEnabled = true;

  Future<void> init() async {
    if (_initialised) return;
    _initialised = true;
    try {
      for (var i = 0; i < _poolSize; i++) {
        final player = AudioPlayer(playerId: 'sfx_$i');
        await player.setPlayerMode(PlayerMode.lowLatency);
        await player.setReleaseMode(ReleaseMode.stop);
        _pool.add(player);
      }
      _ambientPlayer = AudioPlayer(playerId: 'ambient');
      await _ambientPlayer!.setReleaseMode(ReleaseMode.loop);
      await _ambientPlayer!.setVolume(0.28);
    } catch (error) {
      debugPrint('AudioService init failed: $error');
    }
  }

  /// Warms the asset cache so the first hit of a sound is not delayed.
  Future<void> preload(String source) async {
    try {
      await AudioCache.instance.load(source);
    } catch (error) {
      debugPrint('AudioService preload failed for $source: $error');
    }
  }

  void play(String source, {double volume = 1.0}) {
    if (!soundEnabled || _pool.isEmpty) return;
    final player = _pool[_cursor];
    _cursor = (_cursor + 1) % _pool.length;
    unawaited(() async {
      try {
        await player.stop();
        await player.play(AssetSource(source), volume: volume.clamp(0.0, 1.0));
      } catch (error) {
        debugPrint('AudioService play failed for $source: $error');
      }
    }());
  }

  void tap() => play(Sfx.buttonClick, volume: 0.7);

  void vibrate({bool heavy = false}) {
    if (!vibrationEnabled) return;
    try {
      heavy ? HapticFeedback.mediumImpact() : HapticFeedback.selectionClick();
    } catch (error) {
      debugPrint('Haptics failed: $error');
    }
  }

  Future<void> startAmbient(String source, {double volume = 0.28}) async {
    _ambientSource = source;
    if (!musicEnabled) return;
    try {
      await _ambientPlayer?.stop();
      await _ambientPlayer?.setVolume(volume);
      await _ambientPlayer?.play(AssetSource(source), volume: volume);
    } catch (error) {
      debugPrint('AudioService ambient failed: $error');
    }
  }

  Future<void> stopAmbient() async {
    _ambientSource = null;
    try {
      await _ambientPlayer?.stop();
    } catch (error) {
      debugPrint('AudioService stopAmbient failed: $error');
    }
  }

  Future<void> applyMusicSetting(bool enabled) async {
    musicEnabled = enabled;
    if (!enabled) {
      final source = _ambientSource;
      await stopAmbient();
      _ambientSource = source;
    } else if (_ambientSource != null) {
      await startAmbient(_ambientSource!);
    }
  }

  Future<void> dispose() async {
    for (final player in _pool) {
      try {
        await player.dispose();
      } catch (_) {}
    }
    _pool.clear();
    try {
      await _ambientPlayer?.dispose();
    } catch (_) {}
    _ambientPlayer = null;
    _initialised = false;
  }
}

void unawaited(Future<void> future) {
  future.catchError((Object error) => debugPrint('Unawaited audio error: $error'));
}
