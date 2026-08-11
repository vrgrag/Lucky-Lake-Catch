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
import 'boat_upgrade_screen.dart';
import 'crafting_screen.dart';

class BaseScreen extends StatelessWidget {
  const BaseScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final player = context.watch<PlayerState>();

    return OceanScaffold(
      title: 'Island Base',
      subtitle: 'Everything you build here sails with you',
      child: ListView(
        padding: const EdgeInsets.only(bottom: 24),
        children: [
          GamePanel(
            padding: EdgeInsets.zero,
            child: ClipRRect(
              borderRadius: BorderRadius.circular(19),
              child: Stack(
                alignment: Alignment.center,
                children: [
                  SpriteImage(path: GameAssets.islandBase, height: 170),
                  Positioned(
                    right: 12,
                    bottom: 10,
                    child: SpriteImage(path: GameAssets.fisherman, height: 74),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              Expanded(
                child: GameButton(
                  label: 'BOATYARD',
                  icon: Icons.directions_boat_rounded,
                  height: 48,
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => const BoatUpgradeScreen(),
                    ),
                  ),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: GameButton(
                  label: 'WORKSHOP',
                  icon: Icons.build_rounded,
                  height: 48,
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => const CraftingScreen(),
                    ),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 14),
          const SectionTitle('Buildings'),
          for (final building in GameData.buildings) ...[
            _BuildingCard(building: building, player: player),
            const SizedBox(height: 10),
          ],
        ],
      ),
    );
  }
}

class _BuildingCard extends StatelessWidget {
  const _BuildingCard({required this.building, required this.player});

  final BaseBuilding building;
  final PlayerState player;

  @override
  Widget build(BuildContext context) {
    final level = player.baseLevels[building.id]!;
    final maxed = level >= building.maxLevel;
    final coinCost = maxed
        ? 0
        : (building.coinCosts[level] * (1 - player.craftDiscount * 0.5)).round();
    final materialCost = maxed ? 0 : building.materialCosts[level];
    final affordable = !maxed &&
        player.canAfford(coins: coinCost, materials: materialCost);

    return GamePanel(
      child: Column(
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              SizedBox(
                width: 66,
                height: 66,
                child: SpriteImage(path: GameAssets.sprite(building.sprite)),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Expanded(child: Text(building.name, style: AppText.label)),
                        Text(
                          'Lv $level/${building.maxLevel}',
                          style: AppText.caption.copyWith(color: Palette.gold),
                        ),
                      ],
                    ),
                    const SizedBox(height: 2),
                    Text(building.description, style: AppText.caption),
                    const SizedBox(height: 6),
                    Text(
                      building.perk(level),
                      style: AppText.caption.copyWith(color: Palette.leaf),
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
                child: maxed
                    ? Text(
                        'Fully upgraded',
                        style: AppText.label.copyWith(color: Palette.leaf),
                      )
                    : CostTag(
                        coins: coinCost,
                        materials: materialCost,
                        affordable: affordable,
                      ),
              ),
              if (!maxed)
                TapScale(
                  enabled: affordable,
                  onTap: () {
                    if (player.upgradeBuilding(building.id)) {
                      AudioService.instance.play(Sfx.upgradeComplete);
                    }
                  },
                  child: Container(
                    padding:
                        const EdgeInsets.symmetric(horizontal: 16, vertical: 9),
                    decoration: BoxDecoration(
                      gradient: affordable
                          ? Palette.aquaGradient
                          : const LinearGradient(
                              colors: [Color(0x33FFFFFF), Color(0x22FFFFFF)],
                            ),
                      borderRadius: BorderRadius.circular(14),
                    ),
                    child: const Text(
                      'BUILD',
                      style: TextStyle(
                        fontFamily: AppText.display,
                        fontSize: 14,
                        color: Palette.foam,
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
