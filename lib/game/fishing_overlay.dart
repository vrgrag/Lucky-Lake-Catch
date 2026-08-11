import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter/scheduler.dart';

import '../core/audio_service.dart';
import '../core/game_assets.dart';
import '../core/theme.dart';
import '../data/models.dart';
import '../widgets/ui_kit.dart';
import 'expedition_painter.dart';

enum _Stage { casting, waiting, bite, decide, reeling, done }

class FishingResult {
  const FishingResult({this.caught, this.hullPenalty = 0, this.message = ''});

  final FishSpecies? caught;
  final double hullPenalty;
  final String message;
}

/// Timing based catch sequence: wait for the bite, hook it, then reel it in.
class FishingOverlay extends StatefulWidget {
  const FishingOverlay({
    super.key,
    required this.species,
    required this.rodPower,
    required this.rewardValue,
    required this.onFinished,
  });

  final FishSpecies species;
  final double rodPower;
  final int rewardValue;
  final void Function(FishingResult result) onFinished;

  @override
  State<FishingOverlay> createState() => _FishingOverlayState();
}

class _FishingOverlayState extends State<FishingOverlay>
    with SingleTickerProviderStateMixin {
  late final Ticker _ticker;
  final math.Random _random = math.Random();

  _Stage _stage = _Stage.casting;
  double _time = 0;
  double _stageTime = 0;
  double _biteAt = 1.4;
  double _biteWindow = 0.7;
  double _decideTimeout = 2.6;

  double _markerPosition = 0;
  double _markerDirection = 1;
  double _targetCentre = 0.5;
  double _targetWidth = 0.26;
  int _stepsDone = 0;
  String _flash = '';
  double _flashTimer = 0;
  bool _earlyPulled = false;

  @override
  void initState() {
    super.initState();
    _biteAt = 0.9 + _random.nextDouble() * 1.5;
    _biteWindow = (0.42 * widget.rodPower).clamp(0.34, 0.95);
    _targetWidth = (0.20 * widget.rodPower / (1 + _rarityIndex * 0.22)).clamp(0.09, 0.38);
    _rollTarget();
    _ticker = createTicker(_onTick)..start();
  }

  int get _rarityIndex => switch (widget.species.rarity) {
        Rarity.common => 0,
        Rarity.uncommon => 1,
        Rarity.rare => 2,
        Rarity.legendary => 3,
      };

  int get _stepsNeeded => widget.species.reelSteps;

  double get _markerSpeed => 0.85 + _rarityIndex * 0.32 + _stepsDone * 0.16;

  @override
  void dispose() {
    _ticker.dispose();
    super.dispose();
  }

  void _rollTarget() {
    _targetCentre = 0.16 + _random.nextDouble() * 0.68;
  }

  void _onTick(Duration elapsed) {
    final now = elapsed.inMicroseconds / 1000000.0;
    final dt = (now - _time).clamp(0.0, 0.05);
    _time = now;
    _stageTime += dt;
    if (_flashTimer > 0) {
      _flashTimer -= dt;
      if (_flashTimer <= 0) _flash = '';
    }

    switch (_stage) {
      case _Stage.casting:
        if (_stageTime > 0.55) _enter(_Stage.waiting);
      case _Stage.waiting:
        if (_stageTime > _biteAt) {
          AudioService.instance
            ..play(Sfx.fishBite)
            ..vibrate(heavy: true);
          _enter(widget.species.dangerous ? _Stage.decide : _Stage.bite);
        }
      case _Stage.bite:
        if (_stageTime > _biteWindow) {
          _finish(const FishingResult(message: 'The fish slipped away'));
        }
      case _Stage.decide:
        if (_stageTime > _decideTimeout) {
          _finish(const FishingResult(message: 'You cut the line in time'));
        }
      case _Stage.reeling:
        _markerPosition += _markerDirection * _markerSpeed * dt;
        if (_markerPosition >= 1) {
          _markerPosition = 1;
          _markerDirection = -1;
        } else if (_markerPosition <= 0) {
          _markerPosition = 0;
          _markerDirection = 1;
        }
      case _Stage.done:
        break;
    }
    setState(() {});
  }

  void _enter(_Stage stage) {
    _stage = stage;
    _stageTime = 0;
  }

  void _showFlash(String text) {
    _flash = text;
    _flashTimer = 0.8;
  }

  void _onScreenTap() {
    switch (_stage) {
      case _Stage.waiting:
        if (_earlyPulled) {
          _finish(const FishingResult(message: 'You spooked the fish'));
        } else {
          _earlyPulled = true;
          _biteAt = _stageTime + 0.6 + _random.nextDouble();
          _showFlash('Too early!');
          AudioService.instance.vibrate();
        }
      case _Stage.bite:
        _hook();
      case _Stage.reeling:
        _reelTap();
      default:
        break;
    }
  }

  void _hook() {
    _stepsDone = 0;
    _markerPosition = 0;
    _markerDirection = 1;
    _rollTarget();
    _enter(_Stage.reeling);
    _showFlash('Hooked!');
  }

  void _reelTap() {
    final distance = (_markerPosition - _targetCentre).abs();
    if (distance <= _targetWidth / 2) {
      _stepsDone++;
      AudioService.instance.vibrate();
      if (_stepsDone >= _stepsNeeded) {
        final rare = widget.species.rarity == Rarity.rare ||
            widget.species.rarity == Rarity.legendary;
        AudioService.instance.play(rare ? Sfx.rareCatch : Sfx.fishCatch);
        _finish(FishingResult(caught: widget.species, message: 'Landed!'));
      } else {
        _showFlash('Nice pull!');
        _rollTarget();
        _markerDirection = _random.nextBool() ? 1 : -1;
      }
    } else {
      final penalty = widget.species.dangerous ? 14.0 + _rarityIndex * 4 : 0.0;
      _finish(FishingResult(
        hullPenalty: penalty,
        message: widget.species.dangerous
            ? 'It thrashed and hit the hull'
            : 'The line went slack',
      ));
    }
  }

  void _finish(FishingResult result) {
    if (_stage == _Stage.done) return;
    _enter(_Stage.done);
    widget.onFinished(result);
  }

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      behavior: HitTestBehavior.opaque,
      onTap: _onScreenTap,
      child: Container(
        color: const Color(0xCC021B2E),
        child: SafeArea(
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 22, vertical: 18),
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                _Header(stage: _stage, species: widget.species),
                const SizedBox(height: 18),
                _FishStage(
                  species: widget.species,
                  stage: _stage,
                  revealed: _stage == _Stage.reeling || _stage == _Stage.decide,
                  progress: _stepsNeeded == 0 ? 1 : _stepsDone / _stepsNeeded,
                  pulse: _stageTime,
                ),
                const SizedBox(height: 18),
                if (_flash.isNotEmpty)
                  Text(
                    _flash,
                    style: AppText.heading.copyWith(color: Palette.gold, fontSize: 18),
                  )
                else
                  const SizedBox(height: 24),
                const SizedBox(height: 10),
                _buildStageWidget(),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildStageWidget() {
    switch (_stage) {
      case _Stage.casting:
        return Text('Casting the line...', style: AppText.bodyText);
      case _Stage.waiting:
        return Column(
          children: [
            Text('Wait for the float to dip', style: AppText.bodyText),
            const SizedBox(height: 8),
            Icon(
              Icons.touch_app_rounded,
              color: Palette.foam.withValues(alpha: 0.35),
              size: 30,
            ),
          ],
        );
      case _Stage.bite:
        final left = (1 - _stageTime / _biteWindow).clamp(0.0, 1.0);
        return Column(
          children: [
            Text(
              'BITE! TAP NOW',
              style: AppText.title.copyWith(color: Palette.gold, fontSize: 26),
            ),
            const SizedBox(height: 10),
            SizedBox(
              width: 120,
              height: 120,
              child: CustomPaint(painter: _RingPainter(left)),
            ),
          ],
        );
      case _Stage.decide:
        final left = (1 - _stageTime / _decideTimeout).clamp(0.0, 1.0);
        return Column(
          children: [
            Text(
              'DANGEROUS CATCH',
              style: AppText.title.copyWith(color: Palette.danger, fontSize: 22),
            ),
            const SizedBox(height: 4),
            Text(
              'Fighting it risks hull damage, but it pays ${widget.rewardValue} coins.',
              style: AppText.bodyText,
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 10),
            StatBar(value: left, color: Palette.danger, height: 8),
            const SizedBox(height: 12),
            Row(
              children: [
                Expanded(
                  child: _ChoiceButton(
                    label: 'CUT LINE',
                    color: Palette.shallow,
                    onTap: () => _finish(
                      const FishingResult(message: 'You cut the line'),
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: _ChoiceButton(
                    label: 'FIGHT IT',
                    color: Palette.danger,
                    onTap: _hook,
                  ),
                ),
              ],
            ),
          ],
        );
      case _Stage.reeling:
        return Column(
          children: [
            Text(
              'REEL IN  ${_stepsDone + 1}/$_stepsNeeded',
              style: AppText.heading.copyWith(fontSize: 18),
            ),
            const SizedBox(height: 10),
            _ReelBar(
              marker: _markerPosition,
              targetCentre: _targetCentre,
              targetWidth: _targetWidth,
            ),
            const SizedBox(height: 8),
            Text('Tap inside the green band', style: AppText.caption),
          ],
        );
      case _Stage.done:
        return const SizedBox(height: 40);
    }
  }
}

class _Header extends StatelessWidget {
  const _Header({required this.stage, required this.species});

  final _Stage stage;
  final FishSpecies species;

  @override
  Widget build(BuildContext context) {
    final known = stage == _Stage.reeling || stage == _Stage.decide;
    return Column(
      children: [
        Text(
          known ? species.name : 'Something is down there',
          style: AppText.heading,
          textAlign: TextAlign.center,
        ),
        if (known)
          Text(
            species.rarity.label,
            style: AppText.label.copyWith(color: species.rarity.color),
          ),
      ],
    );
  }
}

class _FishStage extends StatelessWidget {
  const _FishStage({
    required this.species,
    required this.stage,
    required this.revealed,
    required this.progress,
    required this.pulse,
  });

  final FishSpecies species;
  final _Stage stage;
  final bool revealed;
  final double progress;
  final double pulse;

  @override
  Widget build(BuildContext context) {
    final size = MediaQuery.of(context).size.width * 0.62;
    return SizedBox(
      height: size * 0.72,
      child: Stack(
        alignment: Alignment.center,
        children: [
          Container(
            width: size,
            height: size * 0.72,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              gradient: RadialGradient(
                colors: [
                  species.rarity.color.withValues(alpha: 0.28),
                  Colors.transparent,
                ],
              ),
            ),
          ),
          if (revealed)
            Transform.translate(
              offset: Offset(math.sin(pulse * 4) * 10, math.cos(pulse * 3) * 6),
              child: SpriteImage(
                path: GameAssets.sprite(species.sprite),
                width: size * 0.85,
              ),
            )
          else
            Opacity(
              opacity: 0.55,
              child: SpriteImage(
                path: GameAssets.floats[0],
                width: 70,
                // Float dips deeper as the bite approaches.
              ),
            ),
          if (revealed)
            Positioned(
              bottom: 0,
              left: 30,
              right: 30,
              child: StatBar(value: progress, color: species.rarity.color, height: 8),
            ),
        ],
      ),
    );
  }
}

class _ReelBar extends StatelessWidget {
  const _ReelBar({
    required this.marker,
    required this.targetCentre,
    required this.targetWidth,
  });

  final double marker;
  final double targetCentre;
  final double targetWidth;

  @override
  Widget build(BuildContext context) {
    return LayoutBuilder(
      builder: (context, constraints) {
        final width = constraints.maxWidth;
        return SizedBox(
          height: 44,
          child: Stack(
            children: [
              Container(
                height: 44,
                decoration: BoxDecoration(
                  color: const Color(0x66011E33),
                  borderRadius: BorderRadius.circular(14),
                  border: Border.all(color: const Color(0x44FFFFFF)),
                ),
              ),
              Positioned(
                left: (targetCentre - targetWidth / 2).clamp(0.0, 1.0) * width,
                width: targetWidth * width,
                top: 0,
                bottom: 0,
                child: Container(
                  decoration: BoxDecoration(
                    gradient: const LinearGradient(
                      colors: [Color(0xAA4CD07D), Color(0xAA2BAA8C)],
                    ),
                    borderRadius: BorderRadius.circular(12),
                    border: Border.all(color: Palette.leaf, width: 1.5),
                  ),
                ),
              ),
              Positioned(
                left: (marker * width - 3).clamp(0.0, width - 6),
                top: -4,
                bottom: -4,
                width: 6,
                child: Container(
                  decoration: BoxDecoration(
                    color: Palette.gold,
                    borderRadius: BorderRadius.circular(4),
                    boxShadow: const [
                      BoxShadow(color: Palette.gold, blurRadius: 10),
                    ],
                  ),
                ),
              ),
            ],
          ),
        );
      },
    );
  }
}

class _ChoiceButton extends StatelessWidget {
  const _ChoiceButton({
    required this.label,
    required this.color,
    required this.onTap,
  });

  final String label;
  final Color color;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: () {
        AudioService.instance.tap();
        onTap();
      },
      child: Container(
        height: 50,
        alignment: Alignment.center,
        decoration: BoxDecoration(
          color: color.withValues(alpha: 0.22),
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: color, width: 1.6),
        ),
        child: Text(
          label,
          style: TextStyle(
            fontFamily: AppText.display,
            fontSize: 16,
            color: color,
            letterSpacing: 0.8,
          ),
        ),
      ),
    );
  }
}

class _RingPainter extends CustomPainter {
  _RingPainter(this.progress);

  final double progress;

  @override
  void paint(Canvas canvas, Size size) {
    final centre = size.center(Offset.zero);
    final radius = size.width / 2 - 6;
    canvas.drawCircle(
      centre,
      radius,
      Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = 5
        ..color = Colors.white.withValues(alpha: 0.18),
    );
    canvas.drawArc(
      Rect.fromCircle(center: centre, radius: radius),
      -math.pi / 2,
      math.pi * 2 * progress,
      false,
      Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = 6
        ..strokeCap = StrokeCap.round
        ..color = Palette.gold,
    );
    canvas.drawCircle(
      centre,
      radius * progress * 0.9,
      Paint()..color = Palette.gold.withValues(alpha: 0.12),
    );
  }

  @override
  bool shouldRepaint(covariant _RingPainter oldDelegate) =>
      oldDelegate.progress != progress;
}
