import 'package:flutter/material.dart';
import 'package:flutter/scheduler.dart';
import 'package:provider/provider.dart';

import '../core/audio_service.dart';
import '../core/game_assets.dart';
import '../core/theme.dart';
import '../data/models.dart';
import '../game/expedition_controller.dart';
import '../game/expedition_painter.dart';
import '../game/fishing_overlay.dart';
import '../state/player_state.dart';
import '../widgets/ui_kit.dart';
import 'results_screen.dart';

class ExpeditionScreen extends StatefulWidget {
  const ExpeditionScreen({super.key, required this.zone});

  final ZoneData zone;

  @override
  State<ExpeditionScreen> createState() => _ExpeditionScreenState();
}

class _ExpeditionScreenState extends State<ExpeditionScreen>
    with SingleTickerProviderStateMixin, WidgetsBindingObserver {
  late final ExpeditionController _controller;
  late final Ticker _ticker;

  Duration _lastTick = Duration.zero;
  double _viewHeight = 800;
  FishSpecies? _hooked;
  _CatchInfo? _catchInfo;
  bool _menuOpen = false;
  bool _resultsShown = false;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _controller = ExpeditionController(
      player: context.read<PlayerState>(),
      zone: widget.zone,
    )..addListener(_onControllerChanged);
    _ticker = createTicker(_onTick)..start();
    AudioService.instance.startAmbient(Sfx.boatMovement, volume: 0.22);
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    _ticker.dispose();
    _controller.removeListener(_onControllerChanged);
    _controller.dispose();
    AudioService.instance.stopAmbient();
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state != AppLifecycleState.resumed && !_controller.finished) {
      setState(() {
        _menuOpen = true;
        _controller.paused = true;
      });
    }
  }

  void _onTick(Duration elapsed) {
    final dt = (elapsed - _lastTick).inMicroseconds / 1000000.0;
    _lastTick = elapsed;
    if (dt <= 0) return;
    _controller.update(dt, _viewHeight);
  }

  void _onControllerChanged() {
    if (_controller.activeSpot != null && _hooked == null && _catchInfo == null) {
      setState(() => _hooked = _controller.rollSpecies());
    }
    if (_controller.finished && !_resultsShown) {
      _resultsShown = true;
      _controller.bankResult();
      WidgetsBinding.instance.addPostFrameCallback((_) => _openResults());
    }
  }

  void _openResults() {
    if (!mounted) return;
    AudioService.instance.stopAmbient();
    Navigator.of(context).pushReplacement(
      MaterialPageRoute<void>(
        builder: (_) => ResultsScreen(
          result: _controller.result!,
          zone: widget.zone,
        ),
      ),
    );
  }

  void _onFishingFinished(FishingResult result) {
    final species = _hooked;
    setState(() => _hooked = null);
    _controller.completeFishing(
      caught: result.caught,
      hullPenalty: result.hullPenalty,
    );
    if (_controller.finished) return;

    if (result.caught != null && species != null) {
      _controller.paused = true;
      setState(() {
        _catchInfo = _CatchInfo(
          species: result.caught!,
          value: _controller.valueOf(result.caught!),
          isNew: (context.read<PlayerState>().caughtFish[result.caught!.id] ?? 0) <= 1,
        );
      });
    } else if (result.message.isNotEmpty) {
      _controller.showToast(result.message);
    }
  }

  void _dismissCatch() {
    setState(() => _catchInfo = null);
    if (!_controller.finished) _controller.paused = false;
  }

  @override
  Widget build(BuildContext context) {
    final quality = context.read<PlayerState>().graphicsQuality;

    return PopScope(
      canPop: false,
      onPopInvokedWithResult: (didPop, _) {
        if (didPop || _controller.finished) return;
        setState(() {
          _menuOpen = true;
          _controller.paused = true;
        });
      },
      child: Scaffold(
        backgroundColor: Palette.abyss,
        body: LayoutBuilder(
          builder: (context, constraints) {
            _viewHeight = constraints.maxHeight;
            return Stack(
              children: [
                Positioned.fill(
                  child: GestureDetector(
                    behavior: HitTestBehavior.opaque,
                    onPanUpdate: (details) => _controller
                        .steer(details.delta.dx / constraints.maxWidth),
                    onTapDown: (details) => _controller
                        .steerTo(details.localPosition.dx / constraints.maxWidth),
                    child: CustomPaint(
                      painter: ExpeditionPainter(
                        controller: _controller,
                        quality: quality,
                      ),
                      size: Size.infinite,
                    ),
                  ),
                ),
                Positioned.fill(
                  child: SafeArea(
                    child: _Hud(
                      controller: _controller,
                      zone: widget.zone,
                      onPause: () => setState(() {
                        _menuOpen = true;
                        _controller.paused = true;
                      }),
                      onReturn: _confirmReturn,
                    ),
                  ),
                ),
                if (_hooked != null)
                  Positioned.fill(
                    child: FishingOverlay(
                      species: _hooked!,
                      rodPower: context.read<PlayerState>().timingMultiplier,
                      rewardValue: _controller.valueOf(_hooked!),
                      onFinished: _onFishingFinished,
                    ),
                  ),
                if (_catchInfo != null)
                  Positioned.fill(
                    child: _CatchPopup(info: _catchInfo!, onDismiss: _dismissCatch),
                  ),
                if (_menuOpen)
                  Positioned.fill(
                    child: _PauseMenu(
                      controller: _controller,
                      onResume: () => setState(() {
                        _menuOpen = false;
                        _controller.paused = _hooked != null || _catchInfo != null;
                      }),
                      onReturn: () {
                        setState(() => _menuOpen = false);
                        _controller.finish(emergency: false);
                      },
                    ),
                  ),
              ],
            );
          },
        ),
      ),
    );
  }

  void _confirmReturn() {
    setState(() {
      _menuOpen = true;
      _controller.paused = true;
    });
  }
}

class _Hud extends StatelessWidget {
  const _Hud({
    required this.controller,
    required this.zone,
    required this.onPause,
    required this.onReturn,
  });

  final ExpeditionController controller;
  final ZoneData zone;
  final VoidCallback onPause;
  final VoidCallback onReturn;

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: controller,
      builder: (context, _) {
        return Padding(
          padding: const EdgeInsets.fromLTRB(12, 8, 12, 12),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(
                    child: _Gauge(
                      icon: Icons.shield_rounded,
                      value: controller.hullRatio,
                      color: controller.hullRatio < 0.3
                          ? Palette.danger
                          : controller.hullRatio < 0.6
                              ? Palette.coral
                              : Palette.leaf,
                      label:
                          '${controller.hull.ceil()}/${controller.maxHull.round()}',
                    ),
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: _Gauge(
                      icon: Icons.inventory_2_rounded,
                      value: controller.cargoRatio,
                      color: controller.cargoFull ? Palette.danger : Palette.gold,
                      label: '${controller.cargoUsed}/${controller.capacity}',
                    ),
                  ),
                  const SizedBox(width: 8),
                  TapScale(
                    onTap: onPause,
                    child: Container(
                      width: 40,
                      height: 40,
                      decoration: BoxDecoration(
                        color: const Color(0x66021F33),
                        borderRadius: BorderRadius.circular(12),
                        border: Border.all(color: const Color(0x44FFFFFF)),
                      ),
                      child: const Icon(Icons.pause_rounded, color: Palette.foam),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  _Pill(
                    icon: Icons.route_rounded,
                    text: '${controller.distance.round()} m',
                    color: Palette.foam,
                  ),
                  const SizedBox(width: 6),
                  _Pill(
                    icon: Icons.trending_up_rounded,
                    text: 'x${controller.valueMultiplier.toStringAsFixed(1)}',
                    color: Palette.gold,
                  ),
                  const SizedBox(width: 6),
                  _Pill(
                    icon: Icons.paid_rounded,
                    text: '${controller.coins}',
                    color: Palette.gold,
                  ),
                ],
              ),
              const Spacer(),
              if (controller.toast != null)
                Center(
                  child: Container(
                    margin: const EdgeInsets.only(bottom: 12),
                    padding:
                        const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
                    decoration: BoxDecoration(
                      color: const Color(0xCC021F33),
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(color: Palette.gold.withValues(alpha: 0.5)),
                    ),
                    child: Text(
                      controller.toast!,
                      style: AppText.label.copyWith(color: Palette.gold),
                    ),
                  ),
                ),
              Row(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Expanded(
                    child: Container(
                      padding: const EdgeInsets.symmetric(
                          horizontal: 12, vertical: 8),
                      decoration: BoxDecoration(
                        color: const Color(0x99021F33),
                        borderRadius: BorderRadius.circular(14),
                        border: Border.all(
                          color: controller.objectiveComplete
                              ? Palette.leaf
                              : const Color(0x33FFFFFF),
                        ),
                      ),
                      child: Row(
                        children: [
                          Icon(
                            controller.objectiveComplete
                                ? Icons.check_circle_rounded
                                : Icons.flag_rounded,
                            size: 16,
                            color: controller.objectiveComplete
                                ? Palette.leaf
                                : Palette.gold,
                          ),
                          const SizedBox(width: 6),
                          Expanded(
                            child: Text(
                              controller.objective,
                              style: AppText.caption.copyWith(color: Palette.foam),
                              maxLines: 2,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(width: 10),
                  TapScale(
                    onTap: onReturn,
                    child: Container(
                      padding: const EdgeInsets.symmetric(
                          horizontal: 16, vertical: 12),
                      decoration: BoxDecoration(
                        gradient: Palette.goldGradient,
                        borderRadius: BorderRadius.circular(16),
                        border: Border.all(color: const Color(0x66FFFFFF)),
                      ),
                      child: const Column(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Icon(Icons.home_rounded,
                              color: Color(0xFF4A2C00), size: 20),
                          Text(
                            'RETURN',
                            style: TextStyle(
                              fontFamily: AppText.display,
                              fontSize: 12,
                              color: Color(0xFF4A2C00),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ],
          ),
        );
      },
    );
  }
}

class _Gauge extends StatelessWidget {
  const _Gauge({
    required this.icon,
    required this.value,
    required this.color,
    required this.label,
  });

  final IconData icon;
  final double value;
  final Color color;
  final String label;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
      decoration: BoxDecoration(
        color: const Color(0x88021F33),
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: const Color(0x33FFFFFF)),
      ),
      child: Row(
        children: [
          Icon(icon, size: 16, color: color),
          const SizedBox(width: 6),
          Expanded(child: StatBar(value: value, color: color, height: 8)),
          const SizedBox(width: 6),
          Text(label, style: AppText.caption.copyWith(color: Palette.foam)),
        ],
      ),
    );
  }
}

class _Pill extends StatelessWidget {
  const _Pill({required this.icon, required this.text, required this.color});

  final IconData icon;
  final String text;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
      decoration: BoxDecoration(
        color: const Color(0x88021F33),
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: color.withValues(alpha: 0.35)),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 14, color: color),
          const SizedBox(width: 4),
          Text(text, style: AppText.caption.copyWith(color: color)),
        ],
      ),
    );
  }
}

class _CatchInfo {
  _CatchInfo({required this.species, required this.value, required this.isNew});

  final FishSpecies species;
  final int value;
  final bool isNew;
}

class _CatchPopup extends StatelessWidget {
  const _CatchPopup({required this.info, required this.onDismiss});

  final _CatchInfo info;
  final VoidCallback onDismiss;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      behavior: HitTestBehavior.opaque,
      onTap: onDismiss,
      child: Container(
        color: const Color(0xCC021B2E),
        alignment: Alignment.center,
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 28),
          child: GamePanel(
            borderColor: info.species.rarity.color,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                if (info.isNew)
                  Container(
                    margin: const EdgeInsets.only(bottom: 8),
                    padding:
                        const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                    decoration: BoxDecoration(
                      color: Palette.gold.withValues(alpha: 0.2),
                      borderRadius: BorderRadius.circular(10),
                      border: Border.all(color: Palette.gold),
                    ),
                    child: Text(
                      'NEW SPECIES',
                      style: AppText.caption.copyWith(
                        color: Palette.gold,
                        fontWeight: FontWeight.w800,
                        letterSpacing: 1.2,
                      ),
                    ),
                  ),
                SpriteImage(
                  path: GameAssets.sprite(info.species.sprite),
                  width: MediaQuery.of(context).size.width * 0.5,
                ),
                const SizedBox(height: 8),
                Text(info.species.name, style: AppText.heading),
                Text(
                  info.species.rarity.label,
                  style: AppText.label.copyWith(color: info.species.rarity.color),
                ),
                const SizedBox(height: 8),
                Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    SpriteImage(path: GameAssets.coins[2], width: 22, height: 22),
                    const SizedBox(width: 6),
                    Text(
                      '+${info.value}',
                      style: AppText.heading.copyWith(color: Palette.gold),
                    ),
                    const SizedBox(width: 14),
                    const Icon(Icons.inventory_2_rounded,
                        size: 18, color: Palette.foam),
                    const SizedBox(width: 4),
                    Text('${info.species.cargo}', style: AppText.label),
                  ],
                ),
                const SizedBox(height: 10),
                Text('Tap to keep sailing', style: AppText.caption),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _PauseMenu extends StatelessWidget {
  const _PauseMenu({
    required this.controller,
    required this.onResume,
    required this.onReturn,
  });

  final ExpeditionController controller;
  final VoidCallback onResume;
  final VoidCallback onReturn;

  @override
  Widget build(BuildContext context) {
    return Container(
      color: const Color(0xE6021B2E),
      alignment: Alignment.center,
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 26),
        child: GamePanel(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text('Hold Position', style: AppText.title.copyWith(fontSize: 24)),
              const SizedBox(height: 6),
              Text(
                'Sail home now and every coin, pearl and fish in the hold is '
                'yours to keep.',
                style: AppText.bodyText,
                textAlign: TextAlign.center,
              ),
              const SizedBox(height: 14),
              _SummaryRow(controller: controller),
              const SizedBox(height: 16),
              GameButton(
                label: 'KEEP FISHING',
                icon: Icons.play_arrow_rounded,
                onTap: onResume,
              ),
              const SizedBox(height: 10),
              GameButton(
                label: 'RETURN TO BASE',
                icon: Icons.home_rounded,
                kind: ButtonStyleKind.gold,
                onTap: onReturn,
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _SummaryRow extends StatelessWidget {
  const _SummaryRow({required this.controller});

  final ExpeditionController controller;

  @override
  Widget build(BuildContext context) {
    final fishCount =
        controller.fishCaught.values.fold(0, (sum, value) => sum + value);
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceAround,
      children: [
        _Item(sprite: GameAssets.coins[2], value: controller.coins),
        _Item(sprite: GameAssets.pearl, value: controller.pearls),
        _Item(sprite: GameAssets.artifact, value: controller.artifacts),
        _Item(sprite: GameAssets.rocks[3], value: controller.materials),
        _Item(sprite: GameAssets.sprite('fish_common_2'), value: fishCount),
      ],
    );
  }
}

class _Item extends StatelessWidget {
  const _Item({required this.sprite, required this.value});

  final String sprite;
  final int value;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        SpriteImage(path: sprite, width: 30, height: 30),
        const SizedBox(height: 2),
        Text('$value', style: AppText.label),
      ],
    );
  }
}
