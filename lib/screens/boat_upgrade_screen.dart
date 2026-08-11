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

class BoatUpgradeScreen extends StatelessWidget {
  const BoatUpgradeScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final player = context.watch<PlayerState>();

    return OceanScaffold(
      title: 'Boatyard',
      subtitle: 'Every upgrade buys you one more risky minute out there',
      child: ListView(
        padding: const EdgeInsets.only(bottom: 24),
        children: [
          GamePanel(
            child: Column(
              children: [
                SpriteImage(
                  path: player.explorerBoat
                      ? GameAssets.boatUpgraded
                      : GameAssets.boatSmall,
                  height: 110,
                ),
                const SizedBox(height: 8),
                Text(
                  player.explorerBoat ? 'Explorer Boat' : 'Small Fishing Boat',
                  style: AppText.heading.copyWith(fontSize: 18),
                ),
                const SizedBox(height: 8),
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceAround,
                  children: [
                    _Chip(label: 'Cargo', value: '${player.cargoCapacity}'),
                    _Chip(label: 'Hull', value: '${player.maxHull}'),
                    _Chip(
                      label: 'Speed',
                      value: '${(player.speedMultiplier * 100).round()}%',
                    ),
                    _Chip(
                      label: 'Armour',
                      value: '-${(player.damageReduction * 100).round()}%',
                    ),
                  ],
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          if (!player.explorerBoat) ...[
            const SectionTitle('New hull'),
            _ExplorerCard(player: player),
            const SizedBox(height: 12),
          ],
          const SectionTitle('Upgrades'),
          for (final track in GameData.boatTracks) ...[
            _TrackCard(track: track, player: player),
            const SizedBox(height: 10),
          ],
          if (player.hullDamage > 0) ...[
            const SectionTitle('Repairs'),
            GamePanel(
              borderColor: Palette.danger.withValues(alpha: 0.6),
              child: Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('Damaged hull', style: AppText.label),
                        Text(
                          'Missing ${player.hullDamage} HP after the last tow home.',
                          style: AppText.caption,
                        ),
                      ],
                    ),
                  ),
                  TapScale(
                    enabled: player.canAffordRepair,
                    onTap: () {
                      if (player.repairBoat()) {
                        AudioService.instance.play(Sfx.boatRepair);
                      }
                    },
                    child: Container(
                      padding:
                          const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                      decoration: BoxDecoration(
                        gradient: Palette.goldGradient,
                        borderRadius: BorderRadius.circular(14),
                      ),
                      child: CostTag(
                        coins: player.repairCost,
                        affordable: player.canAffordRepair,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _Chip extends StatelessWidget {
  const _Chip({required this.label, required this.value});

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        Text(value, style: AppText.label.copyWith(color: Palette.gold)),
        Text(label, style: AppText.caption),
      ],
    );
  }
}

class _TrackCard extends StatelessWidget {
  const _TrackCard({required this.track, required this.player});

  final UpgradeTrack track;
  final PlayerState player;

  @override
  Widget build(BuildContext context) {
    final level = player.boatLevels[track.id]!;
    final maxed = level >= track.maxLevel;
    final cost = maxed ? 0 : track.costs[level];
    final affordable = !maxed && player.coins >= cost;

    return GamePanel(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Icon(track.icon, color: Palette.shallow, size: 20),
              const SizedBox(width: 8),
              Expanded(child: Text(track.name, style: AppText.label)),
              Text(
                'Lv ${level + 1}/${track.maxLevel + 1}',
                style: AppText.caption.copyWith(color: Palette.gold),
              ),
            ],
          ),
          const SizedBox(height: 6),
          Text(track.description, style: AppText.caption),
          const SizedBox(height: 8),
          Row(
            children: [
              for (var i = 0; i <= track.maxLevel; i++)
                Expanded(
                  child: Container(
                    height: 6,
                    margin: const EdgeInsets.symmetric(horizontal: 2),
                    decoration: BoxDecoration(
                      color: i <= level ? Palette.shallow : const Color(0x33FFFFFF),
                      borderRadius: BorderRadius.circular(4),
                    ),
                  ),
                ),
            ],
          ),
          const SizedBox(height: 10),
          Row(
            children: [
              Expanded(
                child: Text(
                  maxed
                      ? 'Maxed at ${track.format(track.values[level])}'
                      : '${track.format(track.values[level])}  ->  '
                          '${track.format(track.values[level + 1])}',
                  style: AppText.bodyText.copyWith(color: Palette.foam),
                ),
              ),
              if (!maxed)
                TapScale(
                  enabled: affordable,
                  onTap: () {
                    if (player.upgradeBoat(track.id)) {
                      AudioService.instance.play(Sfx.upgradeComplete);
                    }
                  },
                  child: Container(
                    padding:
                        const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                    decoration: BoxDecoration(
                      gradient: affordable
                          ? Palette.goldGradient
                          : const LinearGradient(
                              colors: [Color(0x33FFFFFF), Color(0x22FFFFFF)],
                            ),
                      borderRadius: BorderRadius.circular(14),
                    ),
                    child: CostTag(coins: cost, affordable: affordable),
                  ),
                ),
            ],
          ),
        ],
      ),
    );
  }
}

class _ExplorerCard extends StatelessWidget {
  const _ExplorerCard({required this.player});

  final PlayerState player;

  @override
  Widget build(BuildContext context) {
    final affordable = player.canAfford(
      coins: GameData.explorerBoatCoinCost,
      pearls: GameData.explorerBoatPearlCost,
      artifacts: GameData.explorerBoatArtifactCost,
    );

    return GamePanel(
      borderColor: Palette.gold.withValues(alpha: 0.6),
      child: Column(
        children: [
          Row(
            children: [
              SpriteImage(path: GameAssets.boatUpgraded, width: 110),
              const SizedBox(width: 10),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('Explorer Boat', style: AppText.label.copyWith(fontSize: 15)),
                    const SizedBox(height: 4),
                    Text(
                      'A steel hull built for the deep: +4 cargo, +40 hull, '
                      '+12% speed and extra armour.',
                      style: AppText.caption,
                    ),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: 10),
          Row(
            children: [
              Expanded(
                child: CostTag(
                  coins: GameData.explorerBoatCoinCost,
                  pearls: GameData.explorerBoatPearlCost,
                  artifacts: GameData.explorerBoatArtifactCost,
                  affordable: affordable,
                ),
              ),
              TapScale(
                enabled: affordable,
                onTap: () {
                  if (player.buyExplorerBoat()) {
                    AudioService.instance.play(Sfx.upgradeComplete);
                  }
                },
                child: Container(
                  padding:
                      const EdgeInsets.symmetric(horizontal: 18, vertical: 10),
                  decoration: BoxDecoration(
                    gradient: Palette.goldGradient,
                    borderRadius: BorderRadius.circular(14),
                  ),
                  child: const Text(
                    'BUY',
                    style: TextStyle(
                      fontFamily: AppText.display,
                      fontSize: 15,
                      color: Color(0xFF4A2C00),
                    ),
                  ),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}
