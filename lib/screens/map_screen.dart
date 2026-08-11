import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../core/audio_service.dart';
import '../core/game_assets.dart';
import '../core/theme.dart';
import '../data/game_data.dart';
import '../data/models.dart';
import '../game/expedition_painter.dart';
import '../state/player_state.dart';
import '../widgets/ui_kit.dart';
import 'prep_screen.dart';

class MapScreen extends StatelessWidget {
  const MapScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final player = context.watch<PlayerState>();

    return OceanScaffold(
      title: 'Ocean Map',
      subtitle: 'Pick the water you want to work today',
      child: ListView.separated(
        padding: const EdgeInsets.only(bottom: 24),
        itemCount: GameData.zones.length,
        separatorBuilder: (_, __) => const SizedBox(height: 12),
        itemBuilder: (context, index) {
          final zone = GameData.zones[index];
          final unlocked = player.zoneUnlocked(zone.id);
          final previous = index == 0 ? null : GameData.zones[index - 1];
          final available =
              unlocked || previous == null || player.zoneUnlocked(previous.id);
          return _ZoneCard(
            zone: zone,
            unlocked: unlocked,
            available: available,
            selected: player.selectedZone == zone.id,
          );
        },
      ),
    );
  }
}

class _ZoneCard extends StatelessWidget {
  const _ZoneCard({
    required this.zone,
    required this.unlocked,
    required this.available,
    required this.selected,
  });

  final ZoneData zone;
  final bool unlocked;
  final bool available;
  final bool selected;

  @override
  Widget build(BuildContext context) {
    final player = context.read<PlayerState>();

    return TapScale(
      enabled: available,
      playSound: false,
      onTap: () {
        if (unlocked) {
          AudioService.instance.play(Sfx.mapSelect, volume: 0.8);
          player.selectZone(zone.id);
          Navigator.of(context).push(
            MaterialPageRoute<void>(builder: (_) => PrepScreen(zone: zone)),
          );
        } else {
          _tryUnlock(context, player);
        }
      },
      child: GamePanel(
        padding: EdgeInsets.zero,
        borderColor: selected ? Palette.gold : null,
        child: ClipRRect(
          borderRadius: BorderRadius.circular(19),
          child: Stack(
            children: [
              Positioned.fill(
                child: Opacity(
                  opacity: unlocked ? 0.55 : 0.22,
                  child: SpriteImage(path: zone.background, fit: BoxFit.cover),
                ),
              ),
              Positioned.fill(
                child: DecoratedBox(
                  decoration: BoxDecoration(
                    gradient: LinearGradient(
                      begin: Alignment.centerLeft,
                      end: Alignment.centerRight,
                      colors: [
                        const Color(0xE6062A45),
                        const Color(0x99062A45),
                        zone.tint,
                      ],
                    ),
                  ),
                ),
              ),
              Padding(
                padding: const EdgeInsets.all(14),
                child: Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Row(
                            children: [
                              Flexible(
                                child: Text(
                                  zone.name,
                                  style: AppText.heading.copyWith(fontSize: 18),
                                ),
                              ),
                              if (selected) ...[
                                const SizedBox(width: 6),
                                const Icon(Icons.star_rounded,
                                    color: Palette.gold, size: 18),
                              ],
                            ],
                          ),
                          const SizedBox(height: 2),
                          Text(zone.subtitle, style: AppText.caption),
                          const SizedBox(height: 10),
                          Row(
                            children: [
                              _Tag(
                                label: 'Danger ${zone.dangerLabel}',
                                color: zone.danger >= 5
                                    ? Palette.danger
                                    : zone.danger >= 3
                                        ? Palette.coral
                                        : Palette.leaf,
                              ),
                              const SizedBox(width: 6),
                              _Tag(
                                label: 'x${zone.rewardMultiplier.toStringAsFixed(1)} loot',
                                color: Palette.gold,
                              ),
                              const SizedBox(width: 6),
                              _Tag(
                                label: '${(zone.rareChance * 100).round()}% rare',
                                color: Palette.shallow,
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(width: 8),
                    if (unlocked)
                      const Icon(Icons.chevron_right_rounded,
                          color: Palette.foam, size: 30)
                    else
                      Column(
                        children: [
                          Icon(
                            available ? Icons.lock_open_rounded : Icons.lock_rounded,
                            color: available ? Palette.gold : Palette.foam,
                          ),
                          const SizedBox(height: 4),
                          CostTag(
                            coins: zone.unlockCost,
                            affordable: player.coins >= zone.unlockCost,
                          ),
                        ],
                      ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  void _tryUnlock(BuildContext context, PlayerState player) {
    if (!available) return;
    if (player.coins < zone.unlockCost) {
      AudioService.instance.play(Sfx.menuClose, volume: 0.5);
      ScaffoldMessenger.of(context)
        ..clearSnackBars()
        ..showSnackBar(
          SnackBar(
            backgroundColor: Palette.deep,
            content: Text(
              'Need ${zone.unlockCost - player.coins} more coins to chart this zone.',
              style: AppText.bodyText,
            ),
          ),
        );
      return;
    }
    if (player.unlockZone(zone.id)) {
      AudioService.instance.play(Sfx.upgradeComplete);
    }
  }
}

class _Tag extends StatelessWidget {
  const _Tag({required this.label, required this.color});

  final String label;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.18),
        borderRadius: BorderRadius.circular(8),
        border: Border.all(color: color.withValues(alpha: 0.5)),
      ),
      child: Text(
        label,
        style: AppText.caption.copyWith(color: color, fontWeight: FontWeight.w800),
      ),
    );
  }
}
