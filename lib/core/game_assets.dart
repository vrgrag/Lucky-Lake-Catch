/// Central registry of every bundled asset path.
class GameAssets {
  GameAssets._();

  static const String _sprites = 'assets/gen/sprites/';
  static const String _backgrounds = 'assets/gen/bg/';
  static const String _ui = 'assets/gen/ui/';

  // Audio sources are resolved by audioplayers relative to `assets/`.
  static const String _audio = 'audio/';

  static String sprite(String name) => '$_sprites$name.webp';

  static const String loadingPortrait = '${_ui}loading_portrait.webp';
  static const String loadingLandscape = '${_ui}loading_landscape.webp';
  static const String logo = '${_ui}logo.webp';

  static const String bgOcean = '${_backgrounds}bg_ocean.webp';
  static const String bgReef = '${_backgrounds}bg_reef.webp';
  static const String bgRuins = '${_backgrounds}bg_ruins.webp';
  static const String bgStorm = '${_backgrounds}bg_storm.webp';

  static const String boatSmall = '${_sprites}boat_small.webp';
  static const String boatUpgraded = '${_sprites}boat_upgraded.webp';
  static const String boatSmallTop = '${_sprites}boat_small_up.webp';
  static const String boatUpgradedTop = '${_sprites}boat_upgraded_up.webp';
  static const String fisherman = '${_sprites}fisherman.webp';
  static const String islandBase = '${_sprites}island_base.webp';
  static const String dock = '${_sprites}dock.webp';
  static const String lighthouse = '${_sprites}lighthouse.webp';
  static const String buoy = '${_sprites}buoy.webp';
  static const String whirlpool = '${_sprites}whirlpool.webp';
  static const String stormCloud = '${_sprites}storm_cloud.webp';
  static const String shark = '${_sprites}shark.webp';
  static const String seaMonster = '${_sprites}sea_monster.webp';
  static const String pearl = '${_sprites}pearl.webp';
  static const String artifact = '${_sprites}artifact.webp';
  static const String chest = '${_sprites}chest.webp';
  static const String chestSunken = '${_sprites}chest_sunken.webp';
  static const String shipwreck = '${_sprites}shipwreck.webp';
  static const String cave = '${_sprites}cave.webp';

  static const List<String> coins = [
    '${_sprites}coin_1.webp',
    '${_sprites}coin_2.webp',
    '${_sprites}coin_3.webp',
    '${_sprites}coin_4.webp',
  ];
  static const List<String> corals = [
    '${_sprites}coral_1.webp',
    '${_sprites}coral_2.webp',
    '${_sprites}coral_3.webp',
    '${_sprites}coral_4.webp',
  ];
  static const List<String> seaweeds = [
    '${_sprites}seaweed_1.webp',
    '${_sprites}seaweed_2.webp',
    '${_sprites}seaweed_3.webp',
    '${_sprites}seaweed_4.webp',
  ];
  static const List<String> rocks = [
    '${_sprites}rock_1.webp',
    '${_sprites}rock_2.webp',
    '${_sprites}rock_3.webp',
    '${_sprites}rock_4.webp',
  ];
  static const List<String> bubbles = [
    '${_sprites}bubble_1.webp',
    '${_sprites}bubble_2.webp',
    '${_sprites}bubble_3.webp',
    '${_sprites}bubble_4.webp',
  ];
  static const List<String> companions = [
    '${_sprites}companion_1.webp',
    '${_sprites}companion_2.webp',
    '${_sprites}companion_3.webp',
    '${_sprites}companion_4.webp',
  ];
  static const List<String> rods = [
    '${_sprites}rod_1.webp',
    '${_sprites}rod_2.webp',
    '${_sprites}rod_3.webp',
    '${_sprites}rod_4.webp',
  ];
  static const List<String> nets = [
    '${_sprites}net_1.webp',
    '${_sprites}net_2.webp',
    '${_sprites}net_3.webp',
    '${_sprites}net_4.webp',
  ];
  static const List<String> floats = [
    '${_sprites}float_1.webp',
    '${_sprites}float_2.webp',
    '${_sprites}float_3.webp',
    '${_sprites}float_4.webp',
  ];
  static const List<String> lures = [
    '${_sprites}lure_1.webp',
    '${_sprites}lure_2.webp',
    '${_sprites}lure_3.webp',
    '${_sprites}lure_4.webp',
  ];

  /// Everything the loading screen warms up, in the order it is loaded.
  static const List<String> preloadImages = [
    logo,
    bgOcean,
    bgReef,
    bgRuins,
    bgStorm,
    boatSmall,
    boatUpgraded,
    boatSmallTop,
    boatUpgradedTop,
    fisherman,
    islandBase,
    dock,
    lighthouse,
    buoy,
    whirlpool,
    stormCloud,
    shark,
    seaMonster,
    pearl,
    artifact,
    chest,
    chestSunken,
    shipwreck,
    cave,
    '${_sprites}fish_common_1.webp',
    '${_sprites}fish_common_2.webp',
    '${_sprites}fish_common_3.webp',
    '${_sprites}fish_common_4.webp',
    '${_sprites}fish_tropical_1.webp',
    '${_sprites}fish_tropical_2.webp',
    '${_sprites}fish_tropical_3.webp',
    '${_sprites}fish_tropical_4.webp',
    '${_sprites}fish_rare_1.webp',
    '${_sprites}fish_rare_2.webp',
    '${_sprites}fish_rare_3.webp',
    '${_sprites}fish_rare_4.webp',
    '${_sprites}creature_1.webp',
    '${_sprites}creature_2.webp',
    '${_sprites}creature_3.webp',
    '${_sprites}creature_4.webp',
    ...coins,
    ...corals,
    ...seaweeds,
    ...rocks,
    ...bubbles,
    ...companions,
    ...rods,
    ...nets,
    ...floats,
    ...lures,
  ];
}

/// Short handles for the sound effects shipped with the game.
class Sfx {
  Sfx._();

  static const String buttonClick = '${GameAssets._audio}Button_Click_asset.mp3';
  static const String menuOpen = '${GameAssets._audio}Menu_Open_asset.mp3';
  static const String menuClose = '${GameAssets._audio}Menu_Close_asset.mp3';
  static const String mapSelect = '${GameAssets._audio}Map_Location_Select_asset.mp3';
  static const String expeditionStart = '${GameAssets._audio}Expedition_Start_asset.mp3';
  static const String boatMovement = '${GameAssets._audio}Boat_Movement_asset.mp3';
  static const String boatRepair = '${GameAssets._audio}Boat_Repair_asset.mp3';
  static const String fishingCast = '${GameAssets._audio}Fishing_Cast_asset.mp3';
  static const String fishBite = '${GameAssets._audio}Fish_Bite_asset.mp3';
  static const String fishCatch = '${GameAssets._audio}Fish_Catch_asset.mp3';
  static const String rareCatch = '${GameAssets._audio}Rare_Catch_asset.mp3';
  static const String resourceCollect = '${GameAssets._audio}Resource_Collection_asset.mp3';
  static const String stormWarning = '${GameAssets._audio}Storm_Warning_asset.mp3';
  static const String chestOpen = '${GameAssets._audio}Treasure_Chest_Open_asset.mp3';
  static const String upgradeComplete = '${GameAssets._audio}Upgrade_Complete_asset.mp3';

  static const List<String> all = [
    buttonClick,
    menuOpen,
    menuClose,
    mapSelect,
    expeditionStart,
    boatMovement,
    boatRepair,
    fishingCast,
    fishBite,
    fishCatch,
    rareCatch,
    resourceCollect,
    stormWarning,
    chestOpen,
    upgradeComplete,
  ];
}
