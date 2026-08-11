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
import 'expedition_screen.dart';

class PrepScreen extends StatelessWidget {
  const PrepScreen({super.key, required this.zone});

  final ZoneData zone;

  @override
  Widget build(BuildContext context) {
    final player = context.watch<PlayerState>();

    return OceanScaffold(
      title: 'Expedition Prep',
      subtitle: zone.name,
      padding: EdgeInsets.zero,
      child: Column(
        children: [
          Expanded(
            child: ListView(
              padding: const EdgeInsets.fromLTRB(16, 4, 16, 12),
              children: [
                _BoatCard(player: player, zone: zone),
                const SizedBox(height: 12),
                const SectionTitle('Tackle'),
                for (final slot in GearSlot.values) ...[
                  _GearRow(slot: slot, player: player),
                  const SizedBox(height: 8),
                ],
                const SizedBox(height: 4),
                const SectionTitle('Supplies'),
                _ConsumableRow(player: player),
              ],
            ),
          ),
          Container(
            padding: const EdgeInsets.fromLTRB(16, 10, 16, 16),
            decoration: const BoxDecoration(
              color: Color(0xCC03253E),
              border: Border(top: BorderSide(color: Color(0x33FFFFFF))),
            ),
            child: GameButton(
              label: 'CAST OFF',
              icon: Icons.sailing_rounded,
              kind: ButtonStyleKind.gold,
              height: 60,
              onTap: () {
                AudioService.instance.play(Sfx.expeditionStart);
                Navigator.of(context).pushReplacement(
                  MaterialPageRoute<void>(
                    builder: (_) => ExpeditionScreen(zone: zone),
                  ),
                );
              },
            ),
          ),
        ],
      ),
    );
  }
}

class _BoatCard extends StatelessWidget {
  const _BoatCard({required this.player, required this.zone});

  final PlayerState player;
  final ZoneData zone;

  @override
  Widget build(BuildContext context) {
    return GamePanel(
      child: Row(
        children: [
          SpriteImage(
            path: player.explorerBoat ? GameAssets.boatUpgraded : GameAssets.boatSmall,
            width: 110,
          ),
          const SizedBox(width: 10),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  player.explorerBoat ? 'Explorer Boat' : 'Small Fishing Boat',
                  style: AppText.label.copyWith(fontSize: 15),
                ),
                const SizedBox(height: 6),
                _MiniStat(
                  icon: Icons.shield_rounded,
                  label: 'Hull',
                  value: '${player.startingHull}/${player.maxHull}',
                  ratio: player.startingHull / player.maxHull,
                  color: Palette.leaf,
                ),
                _MiniStat(
                  icon: Icons.inventory_2_rounded,
                  label: 'Cargo',
                  value: '${player.cargoCapacity} units',
                  ratio: (player.cargoCapacity / 30).clamp(0.0, 1.0),
                  color: Palette.gold,
                ),
                _MiniStat(
                  icon: Icons.speed_rounded,
                  label: 'Speed',
                  value: '${(player.speedMultiplier * 100).round()}%',
                  ratio: (player.speedMultiplier / 1.8).clamp(0.0, 1.0),
                  color: Palette.shallow,
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _MiniStat extends StatelessWidget {
  const _MiniStat({
    required this.icon,
    required this.label,
    required this.value,
    required this.ratio,
    required this.color,
  });

  final IconData icon;
  final String label;
  final String value;
  final double ratio;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 6),
      child: Row(
        children: [
          Icon(icon, size: 15, color: color),
          const SizedBox(width: 6),
          SizedBox(width: 44, child: Text(label, style: AppText.caption)),
          Expanded(child: StatBar(value: ratio, color: color, height: 7)),
          const SizedBox(width: 6),
          Text(value, style: AppText.caption.copyWith(color: Palette.foam)),
        ],
      ),
    );
  }
}

class _GearRow extends StatelessWidget {
  const _GearRow({required this.slot, required this.player});

  final GearSlot slot;
  final PlayerState player;

  @override
  Widget build(BuildContext context) {
    final tiers = GameData.tiersOf(slot);
    final owned = player.ownedGear[slot]!;
    final equipped = player.equippedGear[slot]!;

    return GamePanel(
      padding: const EdgeInsets.fromLTRB(12, 10, 12, 12),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Text(slot.label, style: AppText.label),
              const SizedBox(width: 8),
              Expanded(
                child: Text(
                  tiers[equipped].name,
                  style: AppText.caption.copyWith(color: Palette.gold),
                  textAlign: TextAlign.right,
                ),
              ),
            ],
          ),
          const SizedBox(height: 8),
          Row(
            children: [
              for (var i = 0; i < tiers.length; i++)
                Expanded(
                  child: Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 3),
                    child: TapScale(
                      enabled: i <= owned,
                      onTap: () => player.equipGear(slot, i),
                      child: Container(
                        height: 66,
                        decoration: BoxDecoration(
                          color: i == equipped
                              ? Palette.gold.withValues(alpha: 0.20)
                              : const Color(0x22011E33),
                          borderRadius: BorderRadius.circular(14),
                          border: Border.all(
                            color: i == equipped
                                ? Palette.gold
                                : const Color(0x33FFFFFF),
                            width: i == equipped ? 1.8 : 1,
                          ),
                        ),
                        child: Stack(
                          alignment: Alignment.center,
                          children: [
                            Padding(
                              padding: const EdgeInsets.all(6),
                              child: SpriteImage(path: GameAssets.sprite(tiers[i].sprite)),
                            ),
                            if (i > owned)
                              const Align(
                                alignment: Alignment.bottomRight,
                                child: Padding(
                                  padding: EdgeInsets.all(4),
                                  child: Icon(Icons.lock_rounded,
                                      size: 14, color: Palette.foam),
                                ),
                              ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
            ],
          ),
          const SizedBox(height: 6),
          Text(
            '${tiers[equipped].statLabel}: ${tiers[equipped].statValue}  -  ${slot.perk}',
            style: AppText.caption,
          ),
        ],
      ),
    );
  }
}

class _ConsumableRow extends StatelessWidget {
  const _ConsumableRow({required this.player});

  final PlayerState player;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        for (final item in Consumable.values)
          Expanded(
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 4),
              child: _ConsumableTile(item: item, player: player),
            ),
          ),
      ],
    );
  }
}

class _ConsumableTile extends StatelessWidget {
  const _ConsumableTile({required this.item, required this.player});

  final Consumable item;
  final PlayerState player;

  @override
  Widget build(BuildContext context) {
    final stock = player.stockOf(item);
    final selected = player.loadout.contains(item.key);

    return TapScale(
      enabled: stock > 0,
      onTap: () => player.toggleLoadout(item),
      child: GamePanel(
        padding: const EdgeInsets.symmetric(vertical: 10, horizontal: 6),
        borderColor: selected ? Palette.leaf : null,
        child: Column(
          children: [
            Icon(
              item.icon,
              color: selected ? Palette.leaf : Palette.foam,
              size: 26,
            ),
            const SizedBox(height: 6),
            FittedBox(
              child: Text(item.label, style: AppText.caption.copyWith(
                color: Palette.foam,
                fontWeight: FontWeight.w800,
              )),
            ),
            Text('x$stock', style: AppText.caption.copyWith(color: Palette.gold)),
          ],
        ),
      ),
    );
  }
}
