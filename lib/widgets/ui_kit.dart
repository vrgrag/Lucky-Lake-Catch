import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../core/audio_service.dart';
import '../core/game_assets.dart';
import '../core/theme.dart';
import '../game/expedition_painter.dart';
import '../state/player_state.dart';

/// Standard screen frame: ocean gradient, header row and resource strip.
class OceanScaffold extends StatelessWidget {
  const OceanScaffold({
    super.key,
    required this.title,
    required this.child,
    this.subtitle,
    this.showResources = true,
    this.trailing,
    this.padding = const EdgeInsets.fromLTRB(16, 8, 16, 16),
  });

  final String title;
  final String? subtitle;
  final Widget child;
  final bool showResources;
  final Widget? trailing;
  final EdgeInsets padding;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: Container(
        decoration: const BoxDecoration(gradient: Palette.skyGradient),
        child: Stack(
          children: [
            const Positioned.fill(child: _BubbleBackdrop()),
            SafeArea(
              child: Column(
                children: [
                  _Header(title: title, subtitle: subtitle, trailing: trailing),
                  if (showResources) const ResourceStrip(),
                  Expanded(
                    child: Padding(padding: padding, child: child),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _Header extends StatelessWidget {
  const _Header({required this.title, this.subtitle, this.trailing});

  final String title;
  final String? subtitle;
  final Widget? trailing;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(10, 10, 12, 4),
      child: Row(
        children: [
          const BackChip(),
          const SizedBox(width: 10),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: AppText.heading.copyWith(shadows: AppText.softShadow),
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
                if (subtitle != null)
                  Text(subtitle!, style: AppText.caption, maxLines: 1),
              ],
            ),
          ),
          if (trailing != null) trailing!,
        ],
      ),
    );
  }
}

class BackChip extends StatelessWidget {
  const BackChip({super.key});

  @override
  Widget build(BuildContext context) {
    return TapScale(
      onTap: () {
        AudioService.instance.play(Sfx.menuClose, volume: 0.6);
        Navigator.of(context).maybePop();
      },
      child: Container(
        width: 42,
        height: 42,
        decoration: BoxDecoration(
          color: const Color(0x33FFFFFF),
          borderRadius: BorderRadius.circular(14),
          border: Border.all(color: const Color(0x44FFFFFF)),
        ),
        child: const Icon(Icons.chevron_left_rounded, color: Palette.foam, size: 28),
      ),
    );
  }
}

/// Coins, pearls, artifacts and materials at a glance.
class ResourceStrip extends StatelessWidget {
  const ResourceStrip({super.key, this.compact = false});

  final bool compact;

  @override
  Widget build(BuildContext context) {
    final player = context.watch<PlayerState>();
    return Padding(
      padding: EdgeInsets.symmetric(horizontal: compact ? 0 : 14, vertical: 4),
      child: Row(
        children: [
          Expanded(
            child: ResourceChip(
              sprite: GameAssets.coins[2],
              value: player.coins,
              color: Palette.gold,
            ),
          ),
          const SizedBox(width: 6),
          Expanded(
            child: ResourceChip(
              sprite: GameAssets.pearl,
              value: player.pearls,
              color: Palette.pearl,
            ),
          ),
          const SizedBox(width: 6),
          Expanded(
            child: ResourceChip(
              sprite: GameAssets.artifact,
              value: player.artifacts,
              color: Palette.shallow,
            ),
          ),
          const SizedBox(width: 6),
          Expanded(
            child: ResourceChip(
              sprite: GameAssets.rocks[3],
              value: player.materials,
              color: Palette.leaf,
            ),
          ),
        ],
      ),
    );
  }
}

class ResourceChip extends StatelessWidget {
  const ResourceChip({
    super.key,
    required this.sprite,
    required this.value,
    required this.color,
  });

  final String sprite;
  final int value;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      height: 34,
      padding: const EdgeInsets.symmetric(horizontal: 6),
      decoration: BoxDecoration(
        color: const Color(0x33021F33),
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: color.withValues(alpha: 0.35)),
      ),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          SpriteImage(path: sprite, width: 22, height: 22),
          const SizedBox(width: 4),
          Flexible(
            child: FittedBox(
              child: Text(
                _format(value),
                style: AppText.label.copyWith(color: color),
              ),
            ),
          ),
        ],
      ),
    );
  }

  static String _format(int value) {
    if (value < 10000) return '$value';
    if (value < 1000000) return '${(value / 1000).toStringAsFixed(1)}k';
    return '${(value / 1000000).toStringAsFixed(1)}M';
  }
}

/// Button press feedback used across the whole game.
class TapScale extends StatefulWidget {
  const TapScale({
    super.key,
    required this.child,
    required this.onTap,
    this.enabled = true,
    this.playSound = true,
  });

  final Widget child;
  final VoidCallback? onTap;
  final bool enabled;
  final bool playSound;

  @override
  State<TapScale> createState() => _TapScaleState();
}

class _TapScaleState extends State<TapScale> {
  bool _down = false;

  @override
  Widget build(BuildContext context) {
    final active = widget.enabled && widget.onTap != null;
    return GestureDetector(
      behavior: HitTestBehavior.opaque,
      onTapDown: active ? (_) => setState(() => _down = true) : null,
      onTapCancel: active ? () => setState(() => _down = false) : null,
      onTapUp: active
          ? (_) {
              setState(() => _down = false);
              if (widget.playSound) AudioService.instance.tap();
              widget.onTap!();
            }
          : null,
      child: AnimatedScale(
        scale: _down ? 0.95 : 1.0,
        duration: const Duration(milliseconds: 90),
        child: Opacity(opacity: active ? 1 : 0.55, child: widget.child),
      ),
    );
  }
}

enum ButtonStyleKind { gold, aqua, danger, ghost }

class GameButton extends StatelessWidget {
  const GameButton({
    super.key,
    required this.label,
    this.onTap,
    this.icon,
    this.kind = ButtonStyleKind.aqua,
    this.enabled = true,
    this.height = 54,
    this.expand = true,
    this.subtitle,
  });

  final String label;
  final String? subtitle;
  final VoidCallback? onTap;
  final IconData? icon;
  final ButtonStyleKind kind;
  final bool enabled;
  final double height;
  final bool expand;

  @override
  Widget build(BuildContext context) {
    final gradient = switch (kind) {
      ButtonStyleKind.gold => Palette.goldGradient,
      ButtonStyleKind.aqua => Palette.aquaGradient,
      ButtonStyleKind.danger => Palette.dangerGradient,
      ButtonStyleKind.ghost => const LinearGradient(
          colors: [Color(0x33FFFFFF), Color(0x22FFFFFF)],
        ),
    };
    final textColor =
        kind == ButtonStyleKind.gold ? const Color(0xFF4A2C00) : Palette.foam;

    return TapScale(
      enabled: enabled,
      onTap: onTap,
      child: Container(
        width: expand ? double.infinity : null,
        height: height,
        padding: const EdgeInsets.symmetric(horizontal: 18),
        decoration: BoxDecoration(
          gradient: gradient,
          borderRadius: BorderRadius.circular(18),
          border: Border.all(color: const Color(0x55FFFFFF), width: 1.4),
          boxShadow: const [
            BoxShadow(color: Color(0x66001C2E), blurRadius: 12, offset: Offset(0, 6)),
          ],
        ),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.center,
          mainAxisSize: MainAxisSize.min,
          children: [
            if (icon != null) ...[
              Icon(icon, color: textColor, size: 22),
              const SizedBox(width: 10),
            ],
            Flexible(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Text(
                    label,
                    style: TextStyle(
                      fontFamily: AppText.display,
                      fontSize: 17,
                      letterSpacing: 0.8,
                      color: textColor,
                    ),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                  if (subtitle != null)
                    Text(
                      subtitle!,
                      style: AppText.caption.copyWith(
                        color: textColor.withValues(alpha: 0.85),
                      ),
                      maxLines: 1,
                    ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class GamePanel extends StatelessWidget {
  const GamePanel({
    super.key,
    required this.child,
    this.padding = const EdgeInsets.all(14),
    this.borderColor,
    this.margin,
  });

  final Widget child;
  final EdgeInsets padding;
  final Color? borderColor;
  final EdgeInsets? margin;

  @override
  Widget build(BuildContext context) {
    return Container(
      margin: margin,
      padding: padding,
      decoration: BoxDecoration(
        gradient: Palette.panelGradient,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(
          color: borderColor ?? const Color(0x3FFFFFFF),
          width: 1.2,
        ),
        boxShadow: const [
          BoxShadow(color: Color(0x44001220), blurRadius: 14, offset: Offset(0, 6)),
        ],
      ),
      child: child,
    );
  }
}

class StatBar extends StatelessWidget {
  const StatBar({
    super.key,
    required this.value,
    required this.color,
    this.height = 10,
    this.background = const Color(0x55011E33),
  });

  final double value;
  final Color color;
  final double height;
  final Color background;

  @override
  Widget build(BuildContext context) {
    return ClipRRect(
      borderRadius: BorderRadius.circular(height),
      child: Stack(
        children: [
          Container(height: height, color: background),
          FractionallySizedBox(
            widthFactor: value.clamp(0.0, 1.0),
            child: Container(
              height: height,
              decoration: BoxDecoration(
                gradient: LinearGradient(
                  colors: [color.withValues(alpha: 0.75), color],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class SectionTitle extends StatelessWidget {
  const SectionTitle(this.text, {super.key, this.trailing});

  final String text;
  final Widget? trailing;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 8, top: 4),
      child: Row(
        children: [
          Expanded(
            child: Text(
              text.toUpperCase(),
              style: AppText.label.copyWith(
                letterSpacing: 1.4,
                color: Palette.shallow,
              ),
            ),
          ),
          if (trailing != null) trailing!,
        ],
      ),
    );
  }
}

class CostTag extends StatelessWidget {
  const CostTag({
    super.key,
    this.coins = 0,
    this.pearls = 0,
    this.artifacts = 0,
    this.materials = 0,
    this.affordable = true,
  });

  final int coins;
  final int pearls;
  final int artifacts;
  final int materials;
  final bool affordable;

  @override
  Widget build(BuildContext context) {
    final items = <Widget>[];
    void add(String sprite, int value) {
      if (value <= 0) return;
      if (items.isNotEmpty) items.add(const SizedBox(width: 8));
      items.add(
        Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            SpriteImage(path: sprite, width: 18, height: 18),
            const SizedBox(width: 3),
            Text(
              '$value',
              style: AppText.label.copyWith(
                color: affordable ? Palette.foam : Palette.danger,
              ),
            ),
          ],
        ),
      );
    }

    add(GameAssets.coins[2], coins);
    add(GameAssets.pearl, pearls);
    add(GameAssets.artifact, artifacts);
    add(GameAssets.rocks[3], materials);

    if (items.isEmpty) {
      return Text('Free', style: AppText.label.copyWith(color: Palette.leaf));
    }
    return Row(mainAxisSize: MainAxisSize.min, children: items);
  }
}

/// Slow drifting bubbles used behind every menu screen.
class _BubbleBackdrop extends StatefulWidget {
  const _BubbleBackdrop();

  @override
  State<_BubbleBackdrop> createState() => _BubbleBackdropState();
}

class _BubbleBackdropState extends State<_BubbleBackdrop>
    with SingleTickerProviderStateMixin {
  late final AnimationController _controller = AnimationController(
    vsync: this,
    duration: const Duration(seconds: 18),
  )..repeat();

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: _controller,
      builder: (context, _) => CustomPaint(
        painter: _BubblePainter(_controller.value),
      ),
    );
  }
}

class _BubblePainter extends CustomPainter {
  _BubblePainter(this.progress);

  final double progress;

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()..color = Colors.white.withValues(alpha: 0.05);
    for (var i = 0; i < 14; i++) {
      final seed = i / 14;
      final x = (seed * 1.7 % 1.0) * size.width;
      final y = size.height - ((progress + seed) % 1.0) * size.height;
      final radius = 6 + (i % 4) * 5.0;
      canvas.drawCircle(Offset(x, y), radius, paint);
    }
  }

  @override
  bool shouldRepaint(covariant _BubblePainter oldDelegate) =>
      oldDelegate.progress != progress;
}
