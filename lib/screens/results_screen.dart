import 'package:flutter/material.dart';

import '../core/audio_service.dart';
import '../core/game_assets.dart';
import '../core/theme.dart';
import '../data/game_data.dart';
import '../data/models.dart';
import '../game/expedition_controller.dart';
import '../game/expedition_painter.dart';
import '../widgets/ui_kit.dart';
import 'prep_screen.dart';

class ResultsScreen extends StatelessWidget {
  const ResultsScreen({super.key, required this.result, required this.zone});

  final ExpeditionResult result;
  final ZoneData zone;

  @override
  Widget build(BuildContext context) {
    final emergency = result.emergency;

    return PopScope(
      canPop: false,
      child: Scaffold(
        body: Container(
          decoration: const BoxDecoration(gradient: Palette.skyGradient),
          child: SafeArea(
            child: Column(
              children: [
                Expanded(
                  child: ListView(
                    padding: const EdgeInsets.fromLTRB(18, 18, 18, 12),
                    children: [
                      Text(
                        emergency ? 'EMERGENCY RETURN' : 'EXPEDITION COMPLETE',
                        textAlign: TextAlign.center,
                        style: AppText.title.copyWith(
                          fontSize: 26,
                          color: emergency ? Palette.danger : Palette.gold,
                        ),
                      ),
                      const SizedBox(height: 4),
                      Text(
                        emergency
                            ? 'The hull gave out. The tow home cost you half the hold.'
                            : 'You tied up at the dock with everything on board.',
                        textAlign: TextAlign.center,
                        style: AppText.bodyText,
                      ),
                      const SizedBox(height: 14),
                      SpriteImage(
                        path: emergency
                            ? GameAssets.lighthouse
                            : GameAssets.islandBase,
                        height: 120,
                      ),
                      const SizedBox(height: 14),
                      GamePanel(
                        child: Column(
                          children: [
                            _Row(
                              label: 'Distance sailed',
                              value: '${result.distance} m',
                            ),
                            _Row(label: 'Zone', value: zone.name),
                            _Row(
                              label: 'Objective',
                              value: result.objectiveComplete
                                  ? 'Complete +${result.objectiveBonus}'
                                  : 'Not finished',
                              color: result.objectiveComplete
                                  ? Palette.leaf
                                  : const Color(0xFF9FC7DE),
                            ),
                          ],
                        ),
                      ),
                      const SizedBox(height: 12),
                      const SectionTitle('Hauled home'),
                      GamePanel(
                        child: Wrap(
                          alignment: WrapAlignment.center,
                          spacing: 18,
                          runSpacing: 12,
                          children: [
                            _Loot(
                              sprite: GameAssets.coins[2],
                              amount: result.coins,
                              label: 'Coins',
                            ),
                            _Loot(
                              sprite: GameAssets.pearl,
                              amount: result.pearls,
                              label: 'Pearls',
                            ),
                            _Loot(
                              sprite: GameAssets.artifact,
                              amount: result.artifacts,
                              label: 'Artifacts',
                            ),
                            _Loot(
                              sprite: GameAssets.rocks[3],
                              amount: result.materials,
                              label: 'Materials',
                            ),
                            _Loot(
                              sprite: GameAssets.chest,
                              amount: result.chests,
                              label: 'Chests',
                            ),
                          ],
                        ),
                      ),
                      const SizedBox(height: 12),
                      const SectionTitle('Catch log'),
                      if (result.fish.isEmpty)
                        GamePanel(
                          child: Text(
                            'No fish made it into the hold this time.',
                            style: AppText.bodyText,
                            textAlign: TextAlign.center,
                          ),
                        )
                      else
                        GamePanel(
                          child: Column(
                            children: [
                              for (final entry in result.fish.entries)
                                _FishRow(
                                  species: GameData.speciesOf(entry.key),
                                  count: entry.value,
                                ),
                            ],
                          ),
                        ),
                      if (result.artifactNames.isNotEmpty) ...[
                        const SizedBox(height: 12),
                        const SectionTitle('Artifacts recovered'),
                        GamePanel(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              for (final name in result.artifactNames)
                                Padding(
                                  padding: const EdgeInsets.symmetric(vertical: 3),
                                  child: Row(
                                    children: [
                                      SpriteImage(
                                        path: GameAssets.artifact,
                                        width: 26,
                                        height: 26,
                                      ),
                                      const SizedBox(width: 8),
                                      Text(name, style: AppText.label),
                                    ],
                                  ),
                                ),
                            ],
                          ),
                        ),
                      ],
                    ],
                  ),
                ),
                Padding(
                  padding: const EdgeInsets.fromLTRB(18, 6, 18, 16),
                  child: Row(
                    children: [
                      Expanded(
                        child: GameButton(
                          label: 'BASE',
                          icon: Icons.home_rounded,
                          onTap: () {
                            AudioService.instance.play(Sfx.menuClose);
                            Navigator.of(context)
                                .popUntil((route) => route.isFirst);
                          },
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: GameButton(
                          label: 'SAIL AGAIN',
                          icon: Icons.refresh_rounded,
                          kind: ButtonStyleKind.gold,
                          onTap: () {
                            AudioService.instance.play(Sfx.expeditionStart);
                            Navigator.of(context).pushReplacement(
                              MaterialPageRoute<void>(
                                builder: (_) => PrepScreen(zone: zone),
                              ),
                            );
                          },
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _Row extends StatelessWidget {
  const _Row({required this.label, required this.value, this.color});

  final String label;
  final String value;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        children: [
          Expanded(child: Text(label, style: AppText.bodyText)),
          Text(
            value,
            style: AppText.label.copyWith(color: color ?? Palette.foam),
          ),
        ],
      ),
    );
  }
}

class _Loot extends StatelessWidget {
  const _Loot({required this.sprite, required this.amount, required this.label});

  final String sprite;
  final int amount;
  final String label;

  @override
  Widget build(BuildContext context) {
    return Opacity(
      opacity: amount > 0 ? 1 : 0.35,
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          SpriteImage(path: sprite, width: 40, height: 40),
          const SizedBox(height: 4),
          Text(
            '+$amount',
            style: AppText.label.copyWith(color: Palette.gold),
          ),
          Text(label, style: AppText.caption),
        ],
      ),
    );
  }
}

class _FishRow extends StatelessWidget {
  const _FishRow({required this.species, required this.count});

  final FishSpecies species;
  final int count;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        children: [
          SpriteImage(
            path: GameAssets.sprite(species.sprite),
            width: 54,
            height: 34,
          ),
          const SizedBox(width: 10),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(species.name, style: AppText.label),
                Text(
                  species.rarity.label,
                  style: AppText.caption.copyWith(color: species.rarity.color),
                ),
              ],
            ),
          ),
          Text('x$count', style: AppText.label.copyWith(color: Palette.gold)),
        ],
      ),
    );
  }
}
