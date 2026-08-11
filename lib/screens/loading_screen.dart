import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter/scheduler.dart';
import 'package:flutter/services.dart';
import 'package:provider/provider.dart';

import '../core/audio_service.dart';
import '../core/game_assets.dart';
import '../core/sprite_bank.dart';
import '../core/theme.dart';
import '../state/player_state.dart';
import 'main_menu_screen.dart';

/// Splash and warm up screen.
///
/// The bar only ever shows work that has actually finished: every asset, sound
/// and the saved profile counts as one step, and the drawn value eases towards
/// the real ratio without being allowed to pass it.
class LoadingScreen extends StatefulWidget {
  const LoadingScreen({super.key});

  @override
  State<LoadingScreen> createState() => _LoadingScreenState();
}

class _LoadingScreenState extends State<LoadingScreen>
    with SingleTickerProviderStateMixin {
  late final Ticker _ticker;

  int _completedSteps = 0;
  int _totalSteps = 1;
  double _shown = 0;
  double _dotsTime = 0;
  bool _workDone = false;
  bool _navigated = false;

  @override
  void initState() {
    super.initState();
    _ticker = createTicker(_onTick)..start();
    WidgetsBinding.instance.addPostFrameCallback((_) => _runLoadingPipeline());
  }

  @override
  void dispose() {
    _ticker.dispose();
    super.dispose();
  }

  double get _realProgress =>
      (_completedSteps / math.max(1, _totalSteps)).clamp(0.0, 1.0);

  void _onTick(Duration elapsed) {
    final target = _realProgress;
    // Ease towards the measured progress, never past it.
    final next = math.min(target, _shown + (target - _shown) * 0.08 + 0.0016);
    setState(() {
      _shown = next;
      _dotsTime = elapsed.inMilliseconds / 1000.0;
    });
    if (_workDone && _shown >= 0.999 && !_navigated) {
      _navigated = true;
      _openMenu();
    }
  }

  Future<void> _runLoadingPipeline() async {
    final player = context.read<PlayerState>();
    final steps = <Future<void> Function()>[
      () => player.load(),
      () => AudioService.instance.init(),
      for (final path in GameAssets.preloadImages) () => SpriteBank.load(path),
      for (final sound in Sfx.all) () => AudioService.instance.preload(sound),
      () => precacheImage(const AssetImage(GameAssets.loadingLandscape), context),
    ];

    setState(() => _totalSteps = steps.length);

    for (final step in steps) {
      try {
        await step();
      } catch (error) {
        debugPrint('Loading step failed: $error');
      }
      if (!mounted) return;
      setState(() => _completedSteps++);
    }

    if (!mounted) return;
    setState(() => _workDone = true);
  }

  Future<void> _openMenu() async {
    await SystemChrome.setPreferredOrientations([
      DeviceOrientation.portraitUp,
      DeviceOrientation.portraitDown,
    ]);
    if (!mounted) return;
    await Navigator.of(context).pushReplacement(
      PageRouteBuilder(
        transitionDuration: const Duration(milliseconds: 450),
        pageBuilder: (_, __, ___) => const MainMenuScreen(),
        transitionsBuilder: (_, animation, __, child) =>
            FadeTransition(opacity: animation, child: child),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final isPortrait =
        MediaQuery.of(context).orientation == Orientation.portrait;
    final percent = (_shown * 100).floor();

    return Scaffold(
      backgroundColor: Palette.abyss,
      body: Stack(
        fit: StackFit.expand,
        children: [
          Image.asset(
            isPortrait ? GameAssets.loadingPortrait : GameAssets.loadingLandscape,
            fit: BoxFit.cover,
            alignment: Alignment.center,
            gaplessPlayback: true,
          ),
          const DecoratedBox(
            decoration: BoxDecoration(
              gradient: LinearGradient(
                begin: Alignment.center,
                end: Alignment.bottomCenter,
                colors: [Color(0x00000000), Color(0xAA001526)],
              ),
            ),
          ),
          SafeArea(
            child: Align(
              alignment: Alignment.bottomCenter,
              child: Padding(
                padding: EdgeInsets.only(bottom: isPortrait ? 46 : 22),
                child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 520),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 28),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        _LoadingLabel(time: _dotsTime, percent: percent),
                        const SizedBox(height: 12),
                        _ProgressBar(value: _shown),
                      ],
                    ),
                  ),
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _LoadingLabel extends StatelessWidget {
  const _LoadingLabel({required this.time, required this.percent});

  final double time;
  final int percent;

  @override
  Widget build(BuildContext context) {
    final dotCount = (time * 2).floor() % 4;
    final dots = '.' * dotCount;
    return Row(
      mainAxisAlignment: MainAxisAlignment.center,
      children: [
        SizedBox(
          width: 128,
          child: Text(
            'Loading$dots',
            textAlign: TextAlign.center,
            style: const TextStyle(
              fontFamily: AppText.display,
              fontSize: 22,
              letterSpacing: 1.6,
              color: Palette.foam,
              shadows: [
                Shadow(color: Color(0xCC00243D), blurRadius: 8, offset: Offset(0, 2)),
              ],
            ),
          ),
        ),
        const SizedBox(width: 6),
        Text(
          '$percent%',
          style: AppText.label.copyWith(
            color: Palette.gold,
            fontSize: 16,
            shadows: AppText.softShadow,
          ),
        ),
      ],
    );
  }
}

class _ProgressBar extends StatelessWidget {
  const _ProgressBar({required this.value});

  final double value;

  @override
  Widget build(BuildContext context) {
    return Container(
      height: 22,
      padding: const EdgeInsets.all(3),
      decoration: BoxDecoration(
        color: const Color(0x99001A2C),
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: const Color(0x66FFFFFF), width: 1.4),
        boxShadow: const [
          BoxShadow(color: Color(0x55000C18), blurRadius: 10, offset: Offset(0, 4)),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(11),
        child: Align(
          alignment: Alignment.centerLeft,
          child: FractionallySizedBox(
            widthFactor: value.clamp(0.0, 1.0),
            child: Container(
              decoration: const BoxDecoration(
                gradient: LinearGradient(
                  begin: Alignment.centerLeft,
                  end: Alignment.centerRight,
                  colors: [Color(0xFF2CD3E8), Color(0xFF4CF0B5), Color(0xFFFFD24A)],
                ),
              ),
              child: Align(
                alignment: Alignment.topCenter,
                child: FractionallySizedBox(
                  heightFactor: 0.45,
                  widthFactor: 1,
                  child: Container(
                    margin: const EdgeInsets.symmetric(horizontal: 4),
                    decoration: BoxDecoration(
                      color: Colors.white.withValues(alpha: 0.28),
                      borderRadius: BorderRadius.circular(8),
                    ),
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
