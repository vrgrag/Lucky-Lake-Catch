import 'dart:math' as math;

import 'package:flutter/foundation.dart';

import '../core/audio_service.dart';
import '../core/game_assets.dart';
import '../data/game_data.dart';
import '../data/models.dart';
import '../state/player_state.dart';

enum EntityKind {
  fishingSpot,
  coin,
  pearl,
  artifact,
  chest,
  salvage,
  reef,
  whirlpool,
  storm,
  predator,
  buoy,
  decor,
}

class WorldEntity {
  WorldEntity({
    required this.kind,
    required this.sprite,
    required this.x,
    required this.worldY,
    required this.size,
    this.payload = 0,
    this.drift = 0,
    this.phase = 0,
  });

  final EntityKind kind;
  final String sprite;
  double x;
  final double worldY;
  final double size;
  int payload;
  double drift;
  double phase;
  bool consumed = false;
  double hitFlash = 0;

  bool get isHazard =>
      kind == EntityKind.reef ||
      kind == EntityKind.whirlpool ||
      kind == EntityKind.storm ||
      kind == EntityKind.predator;
}

class ExpeditionResult {
  ExpeditionResult({
    required this.coins,
    required this.pearls,
    required this.artifacts,
    required this.materials,
    required this.fish,
    required this.distance,
    required this.emergency,
    required this.objectiveComplete,
    required this.objectiveBonus,
    required this.chests,
    required this.artifactNames,
  });

  final int coins;
  final int pearls;
  final int artifacts;
  final int materials;
  final Map<String, int> fish;
  final int distance;
  final bool emergency;
  final bool objectiveComplete;
  final int objectiveBonus;
  final int chests;
  final List<String> artifactNames;

  int get fishCount => fish.values.fold(0, (sum, value) => sum + value);
}

/// Drives one expedition: sailing, spawning, hazards and the loot ledger.
class ExpeditionController extends ChangeNotifier {
  ExpeditionController({required this.player, required this.zone})
      : maxHull = player.maxHull.toDouble(),
        hull = player.startingHull.toDouble(),
        capacity = player.cargoCapacity,
        _random = math.Random() {
    objective = GameData.objectives[_random.nextInt(GameData.objectives.length)];
    hasRepairKit = player.loadout.contains(Consumable.repairKit.key);
    hasBaitBoost = player.loadout.contains(Consumable.baitBoost.key);
    hasSonar = player.loadout.contains(Consumable.sonar.key);
    coins = player.startingCoinBonus;
  }

  final PlayerState player;
  final ZoneData zone;
  final math.Random _random;

  static const double pixelsPerMeter = 46;
  static const double _laneMin = 0.14;
  static const double _laneMax = 0.86;

  final List<WorldEntity> entities = <WorldEntity>[];

  double hull;
  final double maxHull;
  final int capacity;

  double distance = 0;
  double boatX = 0.5;
  double _targetX = 0.5;
  double _boatTilt = 0;
  double _spawnCursor = 14;
  double _elapsed = 0;
  double shake = 0;
  double stormLight = 0;
  double _stormWarningCooldown = 0;

  bool paused = false;
  bool finished = false;
  bool cargoWarning = false;
  double _cargoWarningTimer = 0;

  late final String objective;
  bool objectiveComplete = false;

  bool hasRepairKit;
  bool hasBaitBoost;
  bool hasSonar;
  bool _repairKitUsed = false;

  int coins = 0;
  int pearls = 0;
  int artifacts = 0;
  int materials = 0;
  int chests = 0;
  int cargoUsed = 0;
  final Map<String, int> fishCaught = <String, int>{};
  final List<String> artifactNames = <String>[];

  WorldEntity? activeSpot;
  String? toast;
  double _toastTimer = 0;

  double get boatTilt => _boatTilt;
  double get elapsed => _elapsed;
  double get hullRatio => (hull / maxHull).clamp(0.0, 1.0);
  double get cargoRatio => capacity == 0 ? 1 : (cargoUsed / capacity).clamp(0.0, 1.0);
  bool get cargoFull => cargoUsed >= capacity;

  double get depthFactor => (distance / math.max(1, zone.targetDistance)).clamp(0.0, 1.6);

  double get valueMultiplier =>
      zone.rewardMultiplier * (1 + depthFactor * 0.9) * player.valueMultiplier;

  double get pickupRadius => 42 * player.pickupMultiplier * (hasSonar ? 1.8 : 1.0);

  double get rareChance =>
      (zone.rareChance + player.rareChanceBonus + (hasBaitBoost ? 0.12 : 0) + depthFactor * 0.05)
          .clamp(0.0, 0.75);

  String get boatSprite =>
      player.explorerBoat ? GameAssets.boatUpgradedTop : GameAssets.boatSmallTop;

  // ------------------------------------------------------------------ input

  void steer(double normalizedDelta) {
    _targetX = (_targetX + normalizedDelta).clamp(_laneMin, _laneMax);
  }

  void steerTo(double normalizedX) {
    _targetX = normalizedX.clamp(_laneMin, _laneMax);
  }

  // ------------------------------------------------------------------- loop

  void update(double dt, double viewHeight) {
    if (paused || finished) return;
    final step = dt.clamp(0.0, 0.05);
    _elapsed += step;

    _updateBoat(step);
    _updateWorld(step, viewHeight);
    _updateTimers(step);
    notifyListeners();
  }

  void _updateBoat(double dt) {
    final previous = boatX;
    boatX += (_targetX - boatX) * math.min(1.0, dt * 9);
    final velocity = (boatX - previous) / math.max(dt, 0.001);
    _boatTilt += (velocity.clamp(-1.4, 1.4) * 0.5 - _boatTilt) * math.min(1.0, dt * 8);

    var speed = 5.6 * player.speedMultiplier;
    if (_inWhirlpool) speed *= 0.55;
    if (_inStorm) speed *= 0.75;
    distance += speed * dt;
  }

  bool _inWhirlpool = false;
  bool _inStorm = false;

  void _updateWorld(double dt, double viewHeight) {
    final aheadMeters = viewHeight / pixelsPerMeter + 8;
    while (_spawnCursor < distance + aheadMeters) {
      _spawnRow(_spawnCursor);
      _spawnCursor += 4.5 + _random.nextDouble() * 6.0;
    }

    _inWhirlpool = false;
    _inStorm = false;

    final boatWorldY = distance;
    for (final entity in entities) {
      entity.phase += dt;
      if (entity.hitFlash > 0) entity.hitFlash -= dt;

      switch (entity.kind) {
        case EntityKind.predator:
          if (!entity.consumed) {
            final chase = (boatX - entity.x).clamp(-1.0, 1.0);
            entity.x = (entity.x + chase * dt * 0.16).clamp(0.05, 0.95);
          }
        case EntityKind.decor:
          entity.x += math.sin(entity.phase * 0.8 + entity.worldY) * dt * 0.004;
        default:
          break;
      }

      if (entity.consumed) continue;
      final gap = (entity.worldY - boatWorldY) * pixelsPerMeter;
      if (gap > 260 || gap < -220) continue;

      final dx = (entity.x - boatX).abs() * _laneWidth;
      final dy = gap.abs();

      switch (entity.kind) {
        case EntityKind.whirlpool:
          if (dx < entity.size * 0.55 && dy < entity.size * 0.55) {
            _inWhirlpool = true;
            _targetX = (_targetX + (entity.x - _targetX) * dt * 1.5)
                .clamp(_laneMin, _laneMax);
            _damage(11 * dt, shakeAmount: 2);
          }
        case EntityKind.storm:
          if (dx < entity.size * 0.8 && dy < entity.size * 0.8) {
            _inStorm = true;
            _damage(7 * dt, shakeAmount: 1.5);
            stormLight = math.max(stormLight, _random.nextDouble() < dt * 1.4 ? 1 : stormLight);
            if (_stormWarningCooldown <= 0) {
              _stormWarningCooldown = 6;
              AudioService.instance.play(Sfx.stormWarning, volume: 0.6);
            }
          }
        case EntityKind.reef:
          if (dx < entity.size * 0.34 + 22 && dy < entity.size * 0.34 + 16) {
            entity.consumed = true;
            entity.hitFlash = 0.4;
            _damage(9 + zone.danger * 1.6, shakeAmount: 9);
          }
        case EntityKind.predator:
          if (dx < entity.size * 0.32 + 20 && dy < entity.size * 0.24 + 16) {
            entity.consumed = true;
            _damage(13 + zone.danger * 1.8, shakeAmount: 12);
          }
        case EntityKind.fishingSpot:
          if (dx < 46 && dy < 40) {
            _enterFishing(entity);
          }
        case EntityKind.coin:
        case EntityKind.pearl:
        case EntityKind.artifact:
        case EntityKind.salvage:
        case EntityKind.chest:
          if (dx < pickupRadius && dy < pickupRadius) {
            _collect(entity);
          }
        case EntityKind.buoy:
        case EntityKind.decor:
          break;
      }
    }

    entities.removeWhere(
      (entity) => entity.worldY < distance - 220 / pixelsPerMeter,
    );
  }

  double _laneWidth = 400;

  set laneWidth(double value) => _laneWidth = value;

  void _updateTimers(double dt) {
    if (shake > 0) shake = math.max(0, shake - dt * 22);
    if (stormLight > 0) stormLight = math.max(0, stormLight - dt * 3.2);
    if (_stormWarningCooldown > 0) _stormWarningCooldown -= dt;
    if (_toastTimer > 0) {
      _toastTimer -= dt;
      if (_toastTimer <= 0) toast = null;
    }
    if (_cargoWarningTimer > 0) {
      _cargoWarningTimer -= dt;
      if (_cargoWarningTimer <= 0) cargoWarning = false;
    }
    if (!objectiveComplete && _checkObjective()) {
      objectiveComplete = true;
      showToast('Objective complete!');
      AudioService.instance.play(Sfx.upgradeComplete, volume: 0.7);
    }
    if (hasRepairKit && !_repairKitUsed && hull < maxHull * 0.3) {
      _repairKitUsed = true;
      hull = math.min(maxHull, hull + 45);
      AudioService.instance.play(Sfx.boatRepair);
      showToast('Repair kit used');
    }
  }

  bool _checkObjective() {
    final caught = fishCaught.values.fold(0, (sum, value) => sum + value);
    return switch (objective) {
      'Catch 4 fish before returning' => caught >= 4,
      'Sail past 300 m' => distance >= 300,
      'Bring home a treasure chest' => chests >= 1,
      'Collect 3 pieces of salvage' => materials >= 3,
      'Land one rare or better fish' => fishCaught.keys.any((id) {
          final rarity = GameData.speciesOf(id).rarity;
          return rarity == Rarity.rare || rarity == Rarity.legendary;
        }),
      _ => false,
    };
  }

  // ---------------------------------------------------------------- spawning

  void _spawnRow(double worldY) {
    final depth = depthFactorAt(worldY);
    final danger = zone.hazardDensity * (0.55 + depth * 0.85);
    final weights = <EntityKind, double>{
      EntityKind.fishingSpot: 26,
      EntityKind.coin: 20,
      EntityKind.salvage: 11,
      EntityKind.decor: 24,
      EntityKind.pearl: 3 + depth * 5,
      EntityKind.chest: 2 + depth * 4 + (hasSonar ? 3 : 0),
      EntityKind.buoy: 4,
      EntityKind.reef: 12 * danger,
      EntityKind.predator: 9 * danger,
      EntityKind.whirlpool: zone.danger >= 2 ? 6 * danger : 0,
      EntityKind.storm: zone.danger >= 4 ? 6 * danger : 0,
      EntityKind.artifact: zone.danger >= 3 ? 1.4 + depth * 2.4 : 0,
    };

    final kind = _pickWeighted(weights);
    final x = _laneMin + _random.nextDouble() * (_laneMax - _laneMin);
    entities.add(_buildEntity(kind, x, worldY, depth));
  }

  double depthFactorAt(double worldY) =>
      (worldY / math.max(1, zone.targetDistance)).clamp(0.0, 1.6);

  WorldEntity _buildEntity(EntityKind kind, double x, double worldY, double depth) {
    switch (kind) {
      case EntityKind.fishingSpot:
        return WorldEntity(
          kind: kind,
          sprite: GameAssets.floats[player.equippedGear[GearSlot.float]!],
          x: x,
          worldY: worldY,
          size: 54,
        );
      case EntityKind.coin:
        final tier = math.min(3, (depth * 3).floor() + _random.nextInt(2));
        return WorldEntity(
          kind: kind,
          sprite: GameAssets.coins[tier],
          x: x,
          worldY: worldY,
          size: 46,
          payload: (12 + tier * 9 + _random.nextInt(9)),
        );
      case EntityKind.pearl:
        return WorldEntity(
          kind: kind,
          sprite: GameAssets.pearl,
          x: x,
          worldY: worldY,
          size: 44,
          payload: 1,
        );
      case EntityKind.artifact:
        return WorldEntity(
          kind: kind,
          sprite: GameAssets.artifact,
          x: x,
          worldY: worldY,
          size: 54,
          payload: 1,
        );
      case EntityKind.chest:
        final sunken = depth > 0.5 && _random.nextBool();
        return WorldEntity(
          kind: kind,
          sprite: sunken ? GameAssets.chestSunken : GameAssets.chest,
          x: x,
          worldY: worldY,
          size: 66,
          payload: sunken ? 2 : 1,
        );
      case EntityKind.salvage:
        final wreck = _random.nextDouble() < 0.25;
        return WorldEntity(
          kind: kind,
          sprite: wreck ? GameAssets.shipwreck : GameAssets.rocks[_random.nextInt(4)],
          x: x,
          worldY: worldY,
          size: wreck ? 96 : 50,
          payload: wreck ? 3 : 1,
        );
      case EntityKind.reef:
        return WorldEntity(
          kind: kind,
          sprite: GameAssets.corals[_random.nextInt(4)],
          x: x,
          worldY: worldY,
          size: 66,
        );
      case EntityKind.whirlpool:
        return WorldEntity(
          kind: kind,
          sprite: GameAssets.whirlpool,
          x: x,
          worldY: worldY,
          size: 132,
        );
      case EntityKind.storm:
        return WorldEntity(
          kind: kind,
          sprite: GameAssets.stormCloud,
          x: x,
          worldY: worldY,
          size: 150,
        );
      case EntityKind.predator:
        final elite = depth > 0.6 && _random.nextDouble() < 0.3;
        return WorldEntity(
          kind: kind,
          sprite: elite
              ? (zone.danger >= 6 ? GameAssets.seaMonster : GameAssets.shark)
              : GameAssets.sprite('creature_${1 + _random.nextInt(4)}'),
          x: x,
          worldY: worldY,
          size: elite ? 130 : 96,
        );
      case EntityKind.buoy:
        return WorldEntity(
          kind: kind,
          sprite: GameAssets.buoy,
          x: x,
          worldY: worldY,
          size: 52,
        );
      case EntityKind.decor:
        final roll = _random.nextInt(3);
        final sprite = roll == 0
            ? GameAssets.seaweeds[_random.nextInt(4)]
            : roll == 1
                ? GameAssets.bubbles[_random.nextInt(4)]
                : GameAssets.cave;
        return WorldEntity(
          kind: kind,
          sprite: sprite,
          x: x,
          worldY: worldY,
          size: roll == 2 ? 110 : 56,
          phase: _random.nextDouble() * 6,
        );
    }
  }

  EntityKind _pickWeighted(Map<EntityKind, double> weights) {
    var total = 0.0;
    weights.forEach((_, weight) => total += math.max(0, weight));
    var roll = _random.nextDouble() * total;
    for (final entry in weights.entries) {
      roll -= math.max(0, entry.value);
      if (roll <= 0) return entry.key;
    }
    return EntityKind.decor;
  }

  // -------------------------------------------------------------- interaction

  void _collect(WorldEntity entity) {
    final cargoCost = switch (entity.kind) {
      EntityKind.coin => 0,
      EntityKind.pearl => 1,
      EntityKind.artifact => 2,
      EntityKind.salvage => entity.payload,
      EntityKind.chest => 2,
      _ => 0,
    };
    if (cargoUsed + cargoCost > capacity) {
      _warnCargo();
      return;
    }

    entity.consumed = true;
    cargoUsed += cargoCost;

    switch (entity.kind) {
      case EntityKind.coin:
        coins += (entity.payload * valueMultiplier).round();
        AudioService.instance.play(Sfx.resourceCollect, volume: 0.6);
      case EntityKind.pearl:
        pearls += 1;
        AudioService.instance.play(Sfx.rareCatch, volume: 0.6);
        showToast('Rare pearl secured');
      case EntityKind.artifact:
        artifacts += 1;
        artifactNames.add(
          GameData.artifactNames[_random.nextInt(GameData.artifactNames.length)],
        );
        AudioService.instance.play(Sfx.rareCatch, volume: 0.8);
        showToast('Ancient artifact found');
      case EntityKind.salvage:
        materials += entity.payload;
        AudioService.instance.play(Sfx.resourceCollect, volume: 0.6);
      case EntityKind.chest:
        _openChest(entity);
      default:
        break;
    }
    AudioService.instance.vibrate();
    notifyListeners();
  }

  void _openChest(WorldEntity entity) {
    chests += 1;
    final rich = entity.payload > 1;
    coins += ((rich ? 180 : 90) * valueMultiplier).round();
    if (_random.nextDouble() < (rich ? 0.75 : 0.4)) pearls += 1;
    if (_random.nextDouble() < (rich ? 0.35 : 0.12)) {
      artifacts += 1;
      artifactNames.add(
        GameData.artifactNames[_random.nextInt(GameData.artifactNames.length)],
      );
    }
    materials += 1 + _random.nextInt(rich ? 4 : 2);
    AudioService.instance.play(Sfx.chestOpen);
    showToast(rich ? 'Sunken chest opened!' : 'Treasure chest opened!');
  }

  void _warnCargo() {
    cargoWarning = true;
    _cargoWarningTimer = 2.0;
    showToast('Cargo hold is full - sail home');
  }

  void _damage(double amount, {double shakeAmount = 0}) {
    if (amount <= 0 || finished) return;
    final reduced = amount * (1 - player.damageReduction);
    hull = math.max(0, hull - reduced);
    if (shakeAmount > 0) {
      shake = math.max(shake, shakeAmount);
      AudioService.instance.vibrate(heavy: shakeAmount > 6);
    }
    if (hull <= 0) {
      finish(emergency: true);
    }
  }

  void _enterFishing(WorldEntity entity) {
    if (cargoFull) {
      entity.consumed = true;
      _warnCargo();
      return;
    }
    entity.consumed = true;
    activeSpot = entity;
    paused = true;
    AudioService.instance.play(Sfx.fishingCast);
    notifyListeners();
  }

  /// Rolls the species that is waiting on the hook at the current spot.
  FishSpecies rollSpecies() {
    final pool = zone.fishWeights.keys.map(GameData.speciesOf).toList();
    final premium = pool
        .where((s) => s.rarity == Rarity.rare || s.rarity == Rarity.legendary)
        .toList();
    final standard = pool
        .where((s) => s.rarity == Rarity.common || s.rarity == Rarity.uncommon)
        .toList();

    final wantsPremium = _random.nextDouble() < rareChance;
    final bucket = wantsPremium
        ? (premium.isEmpty ? standard : premium)
        : (standard.isEmpty ? premium : standard);

    final weights = <FishSpecies, double>{
      for (final species in bucket) species: zone.fishWeights[species.id] ?? 1,
    };
    var total = 0.0;
    weights.forEach((_, weight) => total += weight);
    var roll = _random.nextDouble() * total;
    for (final entry in weights.entries) {
      roll -= entry.value;
      if (roll <= 0) return entry.key;
    }
    return bucket.first;
  }

  int valueOf(FishSpecies species) => (species.value * valueMultiplier).round();

  void completeFishing({FishSpecies? caught, double hullPenalty = 0}) {
    activeSpot = null;
    paused = false;
    if (hullPenalty > 0) _damage(hullPenalty, shakeAmount: 8);
    if (caught != null) {
      final value = valueOf(caught);
      coins += value;
      cargoUsed = math.min(capacity, cargoUsed + caught.cargo);
      fishCaught[caught.id] = (fishCaught[caught.id] ?? 0) + 1;
      player.recordCatch(caught.id, value);
    }
    notifyListeners();
  }

  void showToast(String message) {
    toast = message;
    _toastTimer = 2.2;
  }

  // ------------------------------------------------------------------ finish

  ExpeditionResult? result;

  void finish({required bool emergency}) {
    if (finished) return;
    finished = true;
    paused = true;

    final keep = emergency ? 0.5 : 1.0;
    int scale(int value) => (value * keep).floor();

    final fish = <String, int>{};
    fishCaught.forEach((key, value) {
      final kept = emergency ? (value * keep).floor() : value;
      if (kept > 0) fish[key] = kept;
    });

    final bonus = objectiveComplete && !emergency
        ? (140 * zone.rewardMultiplier).round()
        : 0;

    result = ExpeditionResult(
      coins: scale(coins) + bonus,
      pearls: scale(pearls),
      artifacts: scale(artifacts),
      materials: scale(materials),
      fish: fish,
      distance: distance.round(),
      emergency: emergency,
      objectiveComplete: objectiveComplete,
      objectiveBonus: bonus,
      chests: chests,
      artifactNames: emergency
          ? artifactNames.take(scale(artifactNames.length)).toList()
          : artifactNames,
    );
    notifyListeners();
  }

  /// Writes the run into the permanent save.
  void bankResult() {
    final data = result;
    if (data == null) return;
    player.grant(
      coins: data.coins,
      pearls: data.pearls,
      materials: data.materials,
    );
    for (final name in data.artifactNames) {
      player.addArtifact(name);
    }
    for (var i = 0; i < data.chests; i++) {
      player.addChest();
    }
    player.recordExpedition(distance: data.distance, emergency: data.emergency);
    player.consumeLoadout();
  }
}
