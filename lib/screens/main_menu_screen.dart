import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../core/audio_service.dart';
import '../core/game_assets.dart';
import '../core/theme.dart';
import '../game/expedition_painter.dart';
import '../state/player_state.dart';
import '../widgets/ui_kit.dart';
import 'base_screen.dart';
import 'boat_upgrade_screen.dart';
import 'collection_screen.dart';
import 'crafting_screen.dart';
import 'inventory_screen.dart';
import 'map_screen.dart';
import 'settings_screen.dart';
import 'shop_screen.dart';
import 'treasures_screen.dart';

class MainMenuScreen extends StatefulWidget {
  const MainMenuScreen({super.key});

  @override
  State<MainMenuScreen> createState() => _MainMenuScreenState();
}

class _MainMenuScreenState extends State<MainMenuScreen>
    with SingleTickerProviderStateMixin {
  late final AnimationController _float = AnimationController(
    vsync: this,
    duration: const Duration(seconds: 4),
  )..repeat(reverse: true);

  @override
  void dispose() {
    _float.dispose();
    super.dispose();
  }

  void _open(Widget screen) {
    AudioService.instance.play(Sfx.menuOpen, volume: 0.7);
    Navigator.of(context).push(
      MaterialPageRoute<void>(builder: (_) => screen),
    );
  }

  @override
  Widget build(BuildContext context) {
    final player = context.watch<PlayerState>();

    return Scaffold(
      body: Container(
        decoration: const BoxDecoration(gradient: Palette.skyGradient),
        child: Stack(
          children: [
            Positioned(
              left: -40,
              right: -40,
              bottom: -30,
              child: Opacity(
                opacity: 0.5,
                child: SpriteImage(path: GameAssets.islandBase, height: 240),
              ),
            ),
            SafeArea(
              child: Column(
                children: [
                  const SizedBox(height: 6),
                  const ResourceStrip(),
                  Expanded(
                    child: SingleChildScrollView(
                      padding: const EdgeInsets.fromLTRB(18, 4, 18, 20),
                      child: Column(
                        children: [
                          AnimatedBuilder(
                            animation: _float,
                            builder: (context, child) => Transform.translate(
                              offset: Offset(0, math.sin(_float.value * math.pi) * 6),
                              child: child,
                            ),
                            child: SpriteImage(
                              path: GameAssets.logo,
                              height: MediaQuery.of(context).size.height * 0.22,
                            ),
                          ),
                          const SizedBox(height: 4),
                          Text(
                            'Sail out, fish deep, come home rich.',
                            style: AppText.bodyText,
                            textAlign: TextAlign.center,
                          ),
                          const SizedBox(height: 16),
                          if (player.hullDamage > 0) const _RepairNotice(),
                          GameButton(
                            label: 'START EXPEDITION',
                            subtitle: 'Zone: ${_zoneName(player)}',
                            icon: Icons.sailing_rounded,
                            kind: ButtonStyleKind.gold,
                            height: 66,
                            onTap: () => _open(const MapScreen()),
                          ),
                          const SizedBox(height: 14),
                          _MenuGrid(onOpen: _open),
                          const SizedBox(height: 14),
                          _StatsRow(player: player),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  String _zoneName(PlayerState player) {
    return player.selectedZone
        .split('_')
        .map((part) => part.isEmpty ? part : '${part[0].toUpperCase()}${part.substring(1)}')
        .join(' ');
  }
}

class _MenuGrid extends StatelessWidget {
  const _MenuGrid({required this.onOpen});

  final void Function(Widget screen) onOpen;

  @override
  Widget build(BuildContext context) {
    final tiles = <_MenuTileData>[
      _MenuTileData('Island Base', Icons.holiday_village_rounded,
          GameAssets.islandBase, () => onOpen(const BaseScreen())),
      _MenuTileData('Boatyard', Icons.directions_boat_rounded,
          GameAssets.boatSmall, () => onOpen(const BoatUpgradeScreen())),
      _MenuTileData('Collection', Icons.menu_book_rounded,
          GameAssets.sprite('fish_tropical_2'), () => onOpen(const CollectionScreen())),
      _MenuTileData('Treasures', Icons.diamond_rounded, GameAssets.chest,
          () => onOpen(const TreasuresScreen())),
      _MenuTileData('Inventory', Icons.backpack_rounded, GameAssets.pearl,
          () => onOpen(const InventoryScreen())),
      _MenuTileData('Workshop', Icons.build_rounded, GameAssets.nets[1],
          () => onOpen(const CraftingScreen())),
      _MenuTileData('Shop', Icons.storefront_rounded, GameAssets.coins[3],
          () => onOpen(const ShopScreen())),
      _MenuTileData('Settings', Icons.settings_rounded, GameAssets.buoy,
          () => onOpen(const SettingsScreen())),
    ];

    return GridView.builder(
      shrinkWrap: true,
      physics: const NeverScrollableScrollPhysics(),
      itemCount: tiles.length,
      gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
        crossAxisCount: 4,
        mainAxisSpacing: 10,
        crossAxisSpacing: 10,
        childAspectRatio: 0.82,
      ),
      itemBuilder: (context, index) => _MenuTile(data: tiles[index]),
    );
  }
}

class _MenuTileData {
  _MenuTileData(this.label, this.icon, this.sprite, this.onTap);

  final String label;
  final IconData icon;
  final String sprite;
  final VoidCallback onTap;
}

class _MenuTile extends StatelessWidget {
  const _MenuTile({required this.data});

  final _MenuTileData data;

  @override
  Widget build(BuildContext context) {
    return TapScale(
      onTap: data.onTap,
      child: GamePanel(
        padding: const EdgeInsets.symmetric(horizontal: 4, vertical: 8),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Expanded(child: SpriteImage(path: data.sprite)),
            const SizedBox(height: 4),
            FittedBox(
              child: Text(
                data.label,
                style: AppText.caption.copyWith(
                  color: Palette.foam,
                  fontWeight: FontWeight.w800,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _RepairNotice extends StatelessWidget {
  const _RepairNotice();

  @override
  Widget build(BuildContext context) {
    final player = context.watch<PlayerState>();
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: GamePanel(
        borderColor: Palette.danger.withValues(alpha: 0.6),
        child: Row(
          children: [
            const Icon(Icons.warning_amber_rounded, color: Palette.danger),
            const SizedBox(width: 10),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('Hull damaged', style: AppText.label),
                  Text(
                    'Starts the next run at ${player.startingHull}/${player.maxHull} HP.',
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
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                decoration: BoxDecoration(
                  gradient: Palette.goldGradient,
                  borderRadius: BorderRadius.circular(12),
                ),
                child: Column(
                  children: [
                    const Text(
                      'REPAIR',
                      style: TextStyle(
                        fontFamily: AppText.display,
                        fontSize: 13,
                        color: Color(0xFF4A2C00),
                      ),
                    ),
                    Text(
                      '${player.repairCost}',
                      style: AppText.caption.copyWith(
                        color: const Color(0xFF4A2C00),
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _StatsRow extends StatelessWidget {
  const _StatsRow({required this.player});

  final PlayerState player;

  @override
  Widget build(BuildContext context) {
    return GamePanel(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceAround,
        children: [
          _Stat(label: 'Trips', value: '${player.expeditionsRun}'),
          _Stat(label: 'Best run', value: '${player.bestDistance} m'),
          _Stat(label: 'Species', value: '${player.discoveredCount}/18'),
          _Stat(label: 'Chests', value: '${player.chestsOpened}'),
        ],
      ),
    );
  }
}

class _Stat extends StatelessWidget {
  const _Stat({required this.label, required this.value});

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
