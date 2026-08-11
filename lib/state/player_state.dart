import 'dart:async';
import 'dart:convert';

import 'package:flutter/foundation.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../core/audio_service.dart';
import '../data/game_data.dart';
import '../data/models.dart';

/// Everything that survives between expeditions.
class PlayerState extends ChangeNotifier {
  PlayerState();

  static const String _storageKey = 'lucky_lake_catch_save_v1';

  SharedPreferences? _prefs;
  Timer? _writeTimer;

  int coins = 120;
  int pearls = 0;
  int artifacts = 0;
  int materials = 0;

  final Map<GearSlot, int> ownedGear = {
    GearSlot.rod: 0,
    GearSlot.net: 0,
    GearSlot.float: 0,
    GearSlot.lure: 0,
  };
  final Map<GearSlot, int> equippedGear = {
    GearSlot.rod: 0,
    GearSlot.net: 0,
    GearSlot.float: 0,
    GearSlot.lure: 0,
  };

  final Map<String, int> boatLevels = {
    'cargo': 0,
    'hull': 0,
    'speed': 0,
    'stability': 0,
  };
  bool explorerBoat = false;
  int hullDamage = 0;

  final Map<String, int> baseLevels = {
    'dock': 0,
    'warehouse': 0,
    'workshop': 0,
    'lighthouse': 0,
  };

  Set<String> unlockedZones = {'calm_lake'};
  String selectedZone = 'calm_lake';

  final Map<String, int> caughtFish = {};
  final Set<String> foundArtifacts = {};
  int chestsOpened = 0;

  final Map<String, int> consumables = {
    'repairKit': 0,
    'baitBoost': 0,
    'sonar': 0,
  };
  final Set<String> loadout = {};

  bool soundEnabled = true;
  bool musicEnabled = true;
  bool vibrationEnabled = true;
  int graphicsQuality = 2;
  bool tutorialSeen = false;

  int expeditionsRun = 0;
  int bestDistance = 0;
  int totalCoinsEarned = 0;
  int bestCatchValue = 0;
  String bestCatchId = '';

  // ---------------------------------------------------------------- derived

  int get cargoCapacity {
    final base = GameData.boatTracks[0].values[boatLevels['cargo']!].toInt();
    final warehouse = baseLevels['warehouse']! * 2;
    final dock = baseLevels['dock']!;
    final explorer = explorerBoat ? 4 : 0;
    return base + warehouse + dock + explorer;
  }

  int get maxHull {
    final base = GameData.boatTracks[1].values[boatLevels['hull']!].toInt();
    return base + (explorerBoat ? 40 : 0);
  }

  int get startingHull => (maxHull - hullDamage).clamp(20, maxHull);

  double get speedMultiplier =>
      GameData.boatTracks[2].values[boatLevels['speed']!] * (explorerBoat ? 1.12 : 1.0);

  double get damageReduction {
    final base = GameData.boatTracks[3].values[boatLevels['stability']!];
    return (base + (explorerBoat ? 0.06 : 0.0)).clamp(0.0, 0.6);
  }

  double get rareChanceBonus {
    final float = GameData.tiersOf(GearSlot.float)[equippedGear[GearSlot.float]!].power;
    return float + baseLevels['lighthouse']! * 0.02;
  }

  double get pickupMultiplier =>
      GameData.tiersOf(GearSlot.net)[equippedGear[GearSlot.net]!].power;

  double get valueMultiplier =>
      GameData.tiersOf(GearSlot.lure)[equippedGear[GearSlot.lure]!].power;

  double get timingMultiplier =>
      GameData.tiersOf(GearSlot.rod)[equippedGear[GearSlot.rod]!].power;

  int get startingCoinBonus => baseLevels['dock']! * 25;

  double get craftDiscount => baseLevels['workshop']! * 0.10;

  int get repairCost => (hullDamage * 3).ceil();

  int get discoveredCount => caughtFish.keys.length;

  bool zoneUnlocked(String id) => unlockedZones.contains(id);

  bool get canAffordRepair => coins >= repairCost;

  // ------------------------------------------------------------------ setup

  Future<void> load() async {
    try {
      _prefs = await SharedPreferences.getInstance();
      final raw = _prefs?.getString(_storageKey);
      if (raw != null && raw.isNotEmpty) {
        _applyJson(jsonDecode(raw) as Map<String, dynamic>);
      }
    } catch (error) {
      debugPrint('PlayerState load failed: $error');
    }
    AudioService.instance
      ..soundEnabled = soundEnabled
      ..musicEnabled = musicEnabled
      ..vibrationEnabled = vibrationEnabled;
  }

  void _applyJson(Map<String, dynamic> json) {
    int readInt(String key, int fallback) =>
        (json[key] as num?)?.toInt() ?? fallback;

    coins = readInt('coins', coins);
    pearls = readInt('pearls', pearls);
    artifacts = readInt('artifacts', artifacts);
    materials = readInt('materials', materials);
    explorerBoat = json['explorerBoat'] as bool? ?? false;
    hullDamage = readInt('hullDamage', 0);
    chestsOpened = readInt('chestsOpened', 0);
    expeditionsRun = readInt('expeditionsRun', 0);
    bestDistance = readInt('bestDistance', 0);
    totalCoinsEarned = readInt('totalCoinsEarned', 0);
    bestCatchValue = readInt('bestCatchValue', 0);
    bestCatchId = json['bestCatchId'] as String? ?? '';
    graphicsQuality = readInt('graphicsQuality', 2);
    soundEnabled = json['soundEnabled'] as bool? ?? true;
    musicEnabled = json['musicEnabled'] as bool? ?? true;
    vibrationEnabled = json['vibrationEnabled'] as bool? ?? true;
    tutorialSeen = json['tutorialSeen'] as bool? ?? false;
    selectedZone = json['selectedZone'] as String? ?? 'calm_lake';

    final owned = json['ownedGear'] as Map<String, dynamic>?;
    final equipped = json['equippedGear'] as Map<String, dynamic>?;
    for (final slot in GearSlot.values) {
      ownedGear[slot] = (owned?[slot.name] as num?)?.toInt() ?? 0;
      equippedGear[slot] =
          ((equipped?[slot.name] as num?)?.toInt() ?? 0).clamp(0, ownedGear[slot]!);
    }

    final boats = json['boatLevels'] as Map<String, dynamic>?;
    for (final key in boatLevels.keys.toList()) {
      final track = GameData.boatTracks.firstWhere((item) => item.id == key);
      boatLevels[key] =
          ((boats?[key] as num?)?.toInt() ?? 0).clamp(0, track.maxLevel);
    }

    final bases = json['baseLevels'] as Map<String, dynamic>?;
    for (final key in baseLevels.keys.toList()) {
      final building = GameData.buildingOf(key);
      baseLevels[key] =
          ((bases?[key] as num?)?.toInt() ?? 0).clamp(0, building.maxLevel);
    }

    final zones = (json['unlockedZones'] as List<dynamic>?)?.cast<String>();
    unlockedZones = {'calm_lake', ...?zones};
    if (!unlockedZones.contains(selectedZone)) selectedZone = 'calm_lake';

    final caught = json['caughtFish'] as Map<String, dynamic>?;
    caughtFish.clear();
    caught?.forEach((key, value) => caughtFish[key] = (value as num).toInt());

    foundArtifacts
      ..clear()
      ..addAll((json['foundArtifacts'] as List<dynamic>?)?.cast<String>() ?? const []);

    final stock = json['consumables'] as Map<String, dynamic>?;
    for (final key in consumables.keys.toList()) {
      consumables[key] = (stock?[key] as num?)?.toInt() ?? 0;
    }

    loadout
      ..clear()
      ..addAll((json['loadout'] as List<dynamic>?)?.cast<String>() ?? const []);
  }

  Map<String, dynamic> _toJson() => {
        'coins': coins,
        'pearls': pearls,
        'artifacts': artifacts,
        'materials': materials,
        'explorerBoat': explorerBoat,
        'hullDamage': hullDamage,
        'chestsOpened': chestsOpened,
        'expeditionsRun': expeditionsRun,
        'bestDistance': bestDistance,
        'totalCoinsEarned': totalCoinsEarned,
        'bestCatchValue': bestCatchValue,
        'bestCatchId': bestCatchId,
        'graphicsQuality': graphicsQuality,
        'soundEnabled': soundEnabled,
        'musicEnabled': musicEnabled,
        'vibrationEnabled': vibrationEnabled,
        'tutorialSeen': tutorialSeen,
        'selectedZone': selectedZone,
        'ownedGear': {for (final e in ownedGear.entries) e.key.name: e.value},
        'equippedGear': {for (final e in equippedGear.entries) e.key.name: e.value},
        'boatLevels': boatLevels,
        'baseLevels': baseLevels,
        'unlockedZones': unlockedZones.toList(),
        'caughtFish': caughtFish,
        'foundArtifacts': foundArtifacts.toList(),
        'consumables': consumables,
        'loadout': loadout.toList(),
      };

  void _persistSoon() {
    _writeTimer?.cancel();
    _writeTimer = Timer(const Duration(milliseconds: 350), persistNow);
  }

  Future<void> persistNow() async {
    try {
      await _prefs?.setString(_storageKey, jsonEncode(_toJson()));
    } catch (error) {
      debugPrint('PlayerState save failed: $error');
    }
  }

  void _changed() {
    notifyListeners();
    _persistSoon();
  }

  // --------------------------------------------------------------- currency

  bool canAfford({int coins = 0, int pearls = 0, int artifacts = 0, int materials = 0}) {
    return this.coins >= coins &&
        this.pearls >= pearls &&
        this.artifacts >= artifacts &&
        this.materials >= materials;
  }

  bool spend({int coins = 0, int pearls = 0, int artifacts = 0, int materials = 0}) {
    if (!canAfford(
      coins: coins,
      pearls: pearls,
      artifacts: artifacts,
      materials: materials,
    )) {
      return false;
    }
    this.coins -= coins;
    this.pearls -= pearls;
    this.artifacts -= artifacts;
    this.materials -= materials;
    _changed();
    return true;
  }

  void grant({int coins = 0, int pearls = 0, int artifacts = 0, int materials = 0}) {
    this.coins += coins;
    this.pearls += pearls;
    this.artifacts += artifacts;
    this.materials += materials;
    totalCoinsEarned += coins;
    _changed();
  }

  // ------------------------------------------------------------------ gear

  bool buyGear(GearSlot slot, int tierIndex) {
    if (tierIndex != ownedGear[slot]! + 1) return false;
    final tier = GameData.tiersOf(slot)[tierIndex];
    if (!spend(
      coins: tier.coinCost,
      pearls: tier.pearlCost,
      artifacts: tier.artifactCost,
    )) {
      return false;
    }
    ownedGear[slot] = tierIndex;
    equippedGear[slot] = tierIndex;
    _changed();
    return true;
  }

  void equipGear(GearSlot slot, int tierIndex) {
    if (tierIndex > ownedGear[slot]!) return;
    equippedGear[slot] = tierIndex;
    _changed();
  }

  // ------------------------------------------------------------------ boat

  bool upgradeBoat(String trackId) {
    final track = GameData.boatTracks.firstWhere((item) => item.id == trackId);
    final level = boatLevels[trackId]!;
    if (level >= track.maxLevel) return false;
    if (!spend(coins: track.costs[level])) return false;
    boatLevels[trackId] = level + 1;
    _changed();
    return true;
  }

  bool buyExplorerBoat() {
    if (explorerBoat) return false;
    if (!spend(
      coins: GameData.explorerBoatCoinCost,
      pearls: GameData.explorerBoatPearlCost,
      artifacts: GameData.explorerBoatArtifactCost,
    )) {
      return false;
    }
    explorerBoat = true;
    _changed();
    return true;
  }

  bool repairBoat() {
    if (hullDamage <= 0) return false;
    if (!spend(coins: repairCost)) return false;
    hullDamage = 0;
    _changed();
    return true;
  }

  // ------------------------------------------------------------------ base

  bool upgradeBuilding(String id) {
    final building = GameData.buildingOf(id);
    final level = baseLevels[id]!;
    if (level >= building.maxLevel) return false;
    final coinCost = (building.coinCosts[level] * (1 - craftDiscount * 0.5)).round();
    if (!spend(coins: coinCost, materials: building.materialCosts[level])) {
      return false;
    }
    baseLevels[id] = level + 1;
    _changed();
    return true;
  }

  // ----------------------------------------------------------------- zones

  bool unlockZone(String id) {
    final zone = GameData.zoneOf(id);
    if (unlockedZones.contains(id)) return false;
    if (!spend(coins: zone.unlockCost)) return false;
    unlockedZones.add(id);
    selectedZone = id;
    _changed();
    return true;
  }

  void selectZone(String id) {
    if (!unlockedZones.contains(id)) return;
    selectedZone = id;
    _changed();
  }

  // ----------------------------------------------------------- consumables

  int stockOf(Consumable item) => consumables[item.key] ?? 0;

  bool buyConsumable(Consumable item) {
    if (!spend(coins: item.shopPrice)) return false;
    consumables[item.key] = stockOf(item) + 1;
    _changed();
    return true;
  }

  bool craftConsumable(Consumable item) {
    final cost = (item.craftCost * (1 - craftDiscount)).ceil();
    if (!spend(materials: cost)) return false;
    consumables[item.key] = stockOf(item) + 1;
    _changed();
    return true;
  }

  void toggleLoadout(Consumable item) {
    if (loadout.contains(item.key)) {
      loadout.remove(item.key);
    } else if (stockOf(item) > 0) {
      loadout.add(item.key);
    }
    _changed();
  }

  /// Removes the consumables that were taken on the expedition.
  void consumeLoadout() {
    for (final key in loadout.toList()) {
      final left = (consumables[key] ?? 0) - 1;
      consumables[key] = left < 0 ? 0 : left;
      if (consumables[key] == 0) loadout.remove(key);
    }
    _changed();
  }

  // ------------------------------------------------------------- results

  void recordCatch(String fishId, int value) {
    caughtFish[fishId] = (caughtFish[fishId] ?? 0) + 1;
    if (value > bestCatchValue) {
      bestCatchValue = value;
      bestCatchId = fishId;
    }
    _changed();
  }

  void recordExpedition({required int distance, required bool emergency}) {
    expeditionsRun += 1;
    if (distance > bestDistance) bestDistance = distance;
    if (emergency) {
      hullDamage = (maxHull * 0.4).round();
    }
    _changed();
  }

  void addArtifact(String name) {
    foundArtifacts.add(name);
    artifacts += 1;
    _changed();
  }

  void addChest() {
    chestsOpened += 1;
    _changed();
  }

  // ---------------------------------------------------------------- settings

  void setSound(bool value) {
    soundEnabled = value;
    AudioService.instance.soundEnabled = value;
    _changed();
  }

  void setMusic(bool value) {
    musicEnabled = value;
    AudioService.instance.applyMusicSetting(value);
    _changed();
  }

  void setVibration(bool value) {
    vibrationEnabled = value;
    AudioService.instance.vibrationEnabled = value;
    _changed();
  }

  void setGraphics(int value) {
    graphicsQuality = value.clamp(0, 2);
    _changed();
  }

  void markTutorialSeen() {
    if (tutorialSeen) return;
    tutorialSeen = true;
    _changed();
  }

  @override
  void dispose() {
    _writeTimer?.cancel();
    super.dispose();
  }
}
