import 'package:flutter/material.dart';

import '../core/theme.dart';

enum Rarity { common, uncommon, rare, legendary }

extension RarityInfo on Rarity {
  String get label => switch (this) {
        Rarity.common => 'Common',
        Rarity.uncommon => 'Uncommon',
        Rarity.rare => 'Rare',
        Rarity.legendary => 'Legendary',
      };

  Color get color => switch (this) {
        Rarity.common => const Color(0xFF9FD8EE),
        Rarity.uncommon => Palette.leaf,
        Rarity.rare => Palette.shallow,
        Rarity.legendary => Palette.gold,
      };
}

class FishSpecies {
  const FishSpecies({
    required this.id,
    required this.name,
    required this.sprite,
    required this.rarity,
    required this.value,
    required this.cargo,
    required this.reelSteps,
    this.dangerous = false,
    this.description = '',
  });

  final String id;
  final String name;
  final String sprite;
  final Rarity rarity;
  final int value;
  final int cargo;
  final int reelSteps;
  final bool dangerous;
  final String description;
}

class ZoneData {
  const ZoneData({
    required this.id,
    required this.name,
    required this.subtitle,
    required this.background,
    required this.tint,
    required this.unlockCost,
    required this.danger,
    required this.rewardMultiplier,
    required this.rareChance,
    required this.hazardDensity,
    required this.fishWeights,
    required this.targetDistance,
  });

  final String id;
  final String name;
  final String subtitle;
  final String background;
  final Color tint;
  final int unlockCost;
  final int danger;
  final double rewardMultiplier;
  final double rareChance;
  final double hazardDensity;
  final Map<String, double> fishWeights;
  final int targetDistance;

  String get dangerLabel => switch (danger) {
        0 => 'Safe',
        1 => 'Low',
        2 => 'Low',
        3 => 'Medium',
        4 => 'Medium',
        5 => 'High',
        6 => 'High',
        _ => 'Extreme',
      };
}

class GearTier {
  const GearTier({
    required this.name,
    required this.sprite,
    required this.coinCost,
    required this.pearlCost,
    required this.artifactCost,
    required this.statLabel,
    required this.statValue,
    required this.power,
  });

  final String name;
  final String sprite;
  final int coinCost;
  final int pearlCost;
  final int artifactCost;
  final String statLabel;
  final String statValue;

  /// Multiplier or bonus applied by the gear, meaning depends on the slot.
  final double power;
}

enum GearSlot { rod, net, float, lure }

extension GearSlotInfo on GearSlot {
  String get label => switch (this) {
        GearSlot.rod => 'Rod',
        GearSlot.net => 'Net',
        GearSlot.float => 'Float',
        GearSlot.lure => 'Lure',
      };

  String get perk => switch (this) {
        GearSlot.rod => 'Wider hook and reel timing',
        GearSlot.net => 'Larger loot pickup radius',
        GearSlot.float => 'Higher rare fish chance',
        GearSlot.lure => 'More value per catch',
      };
}

class UpgradeTrack {
  const UpgradeTrack({
    required this.id,
    required this.name,
    required this.description,
    required this.icon,
    required this.costs,
    required this.values,
    required this.format,
  });

  final String id;
  final String name;
  final String description;
  final IconData icon;

  /// Cost to move from index i to i + 1.
  final List<int> costs;
  final List<double> values;
  final String Function(double) format;

  int get maxLevel => values.length - 1;
}

class BaseBuilding {
  const BaseBuilding({
    required this.id,
    required this.name,
    required this.sprite,
    required this.description,
    required this.perk,
    required this.coinCosts,
    required this.materialCosts,
  });

  final String id;
  final String name;
  final String sprite;
  final String description;
  final String Function(int level) perk;
  final List<int> coinCosts;
  final List<int> materialCosts;

  int get maxLevel => coinCosts.length;
}

enum Consumable { repairKit, baitBoost, sonar }

extension ConsumableInfo on Consumable {
  String get key => name;

  String get label => switch (this) {
        Consumable.repairKit => 'Repair Kit',
        Consumable.baitBoost => 'Bait Boost',
        Consumable.sonar => 'Sonar Buoy',
      };

  String get description => switch (this) {
        Consumable.repairKit => 'Auto repairs 45 hull once the boat drops below 30%.',
        Consumable.baitBoost => 'Adds +12% rare fish chance for the whole expedition.',
        Consumable.sonar => 'Reveals extra treasure and doubles loot pickup radius.',
      };

  IconData get icon => switch (this) {
        Consumable.repairKit => Icons.handyman_rounded,
        Consumable.baitBoost => Icons.auto_awesome_rounded,
        Consumable.sonar => Icons.radar_rounded,
      };

  int get shopPrice => switch (this) {
        Consumable.repairKit => 180,
        Consumable.baitBoost => 240,
        Consumable.sonar => 300,
      };

  int get craftCost => switch (this) {
        Consumable.repairKit => 8,
        Consumable.baitBoost => 12,
        Consumable.sonar => 16,
      };
}

class LootStack {
  LootStack({
    required this.label,
    required this.sprite,
    required this.rarity,
    this.count = 1,
    this.value = 0,
  });

  final String label;
  final String sprite;
  final Rarity rarity;
  int count;
  int value;
}
