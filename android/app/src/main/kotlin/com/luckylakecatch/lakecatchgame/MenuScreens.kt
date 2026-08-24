package com.luckylakecatch.lakecatchgame

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Sailing
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MainMenuScreen(store: GameStore, onOpen: (GameScreen) -> Unit) {
    var showDaily by remember { mutableStateOf(false) }
    val tiles = listOf(
        MenuTile("Island Base", R.drawable.island_base, Icons.Rounded.Anchor, GameScreen.BASE),
        MenuTile("Boatyard", R.drawable.boat_small, Icons.Rounded.DirectionsBoat, GameScreen.BOAT),
        MenuTile("Collection", R.drawable.fish_tropical_2, Icons.Rounded.MenuBook, GameScreen.COLLECTION),
        MenuTile("Treasures", R.drawable.chest, Icons.Rounded.AutoAwesome, GameScreen.TREASURES),
        MenuTile("Inventory", R.drawable.pearl, Icons.Rounded.Inventory2, GameScreen.INVENTORY),
        MenuTile("Workshop", R.drawable.net_2, Icons.Rounded.Build, GameScreen.CRAFT),
        MenuTile("Shop", R.drawable.coin_4, Icons.Rounded.Storefront, GameScreen.SHOP),
        MenuTile("Settings", R.drawable.buoy, Icons.Rounded.Settings, GameScreen.SETTINGS),
    )
    OceanBackground {
        Box(Modifier.fillMaxSize()) {
            AssetImage(
                R.drawable.island_base,
                Modifier.fillMaxWidth().height(245.dp).align(Alignment.BottomCenter),
            )
            Column(
                Modifier.fillMaxSize().safeDrawingPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ResourceStrip(store)
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AssetImage(R.drawable.logo, Modifier.height(180.dp))
                    Text(
                        "Sail out, fish deep, come home rich.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    if (store.dailyRewardAvailable) {
                        GamePanel(
                            Modifier.fillMaxWidth().padding(bottom = 10.dp)
                                .clickable { SoundFx.click(); showDaily = true },
                            accent = OceanColors.Gold.copy(.6f),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AssetImage(R.drawable.chest, Modifier.size(46.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Daily reward ready!", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Day ${store.nextDailyDay} of ${GameData.dailyRewards.size} — tap to claim",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                                Text(
                                    "CLAIM",
                                    style = MaterialTheme.typography.labelLarge.copy(color = OceanColors.Gold),
                                )
                            }
                        }
                    }
                    if (store.hullDamage > 0) {
                        GamePanel(
                            Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            accent = OceanColors.Danger.copy(.6f),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Shield, null, tint = OceanColors.Danger)
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Hull damaged", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Next run starts at ${store.maxHull - store.hullDamage}/${store.maxHull} HP",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                                Text(
                                    "REPAIR ${store.hullDamage * 3}",
                                    style = MaterialTheme.typography.labelLarge.copy(color = OceanColors.Gold),
                                    modifier = Modifier.clickable {
                                        if (store.repair()) SoundFx.play(R.raw.boat_repair)
                                    },
                                )
                            }
                        }
                    }
                    GameButton(
                        "START EXPEDITION",
                        Modifier.fillMaxWidth().height(64.dp),
                        gold = true,
                    ) { onOpen(GameScreen.MAP) }
                    Spacer(Modifier.height(12.dp))
                    tiles.chunked(4).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { tile ->
                                MenuTileView(tile, Modifier.weight(1f)) { onOpen(tile.screen) }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    GamePanel(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            MiniStat("Trips", "${store.expeditions}")
                            MiniStat("Best run", "${store.bestDistance} m")
                            MiniStat("Species", "${store.discovered}/${GameData.fish.size}")
                            MiniStat("Chests", "${store.chests}")
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
            if (showDaily) {
                DailyRewardDialog(store) { showDaily = false }
            }
        }
    }
}

private data class MenuTile(
    val title: String,
    val image: Int,
    val icon: ImageVector,
    val screen: GameScreen,
)

@Composable
private fun MenuTileView(tile: MenuTile, modifier: Modifier, onClick: () -> Unit) {
    GamePanel(
        modifier.height(94.dp).clickable { SoundFx.click(); onClick() },
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AssetImage(tile.image, Modifier.weight(1f))
            Text(tile.title, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.labelLarge.copy(color = OceanColors.Gold))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun MapScreen(store: GameStore, onBack: () -> Unit, onZone: (Zone) -> Unit) {
    OceanBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            ScreenHeader("Ocean Map", "Choose how much risk to take", onBack)
            ResourceStrip(store)
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                items(GameData.zones) { zone ->
                    val index = GameData.zones.indexOf(zone)
                    val unlocked = store.unlockedZones[zone.id] == true
                    val available = index == 0 || store.unlockedZones[GameData.zones[index - 1].id] == true
                    ZoneCard(zone, unlocked, available, store.coins >= zone.unlockCost) {
                        when {
                            unlocked -> {
                                SoundFx.play(R.raw.map_location_select)
                                onZone(zone)
                            }
                            available && store.unlock(zone) -> {
                                SoundFx.play(R.raw.upgrade_complete)
                                onZone(zone)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun ZoneCard(
    zone: Zone,
    unlocked: Boolean,
    available: Boolean,
    affordable: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, Color.White.copy(.22f), RoundedCornerShape(20.dp))
            .clickable(enabled = available) { SoundFx.click(); onClick() },
    ) {
        Image(
            painterResource(zone.background),
            null,
            Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = if (unlocked) .65f else .28f,
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(Color(0xF0062A45), Color(0x66062A45))),
            ),
        )
        Row(
            Modifier.fillMaxSize().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(zone.name, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp))
                Text(zone.subtitle, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoTag("Danger ${zone.danger}", if (zone.danger > 4) OceanColors.Danger else OceanColors.Leaf)
                    InfoTag("x${zone.multiplier}", OceanColors.Gold)
                    InfoTag("${(zone.rareChance * 100).toInt()}% rare", OceanColors.Aqua)
                }
            }
            if (unlocked) {
                Text("SAIL", style = MaterialTheme.typography.labelLarge.copy(color = OceanColors.Gold))
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (available) "UNLOCK" else "LOCKED", style = MaterialTheme.typography.labelMedium)
                    CostLine(coins = zone.unlockCost)
                    if (available && !affordable) {
                        Text("Need more", style = MaterialTheme.typography.labelMedium.copy(color = OceanColors.Danger))
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoTag(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(color = color, fontSize = 10.sp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(.16f))
            .border(1.dp, color.copy(.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

@Composable
fun PrepScreen(store: GameStore, zone: Zone, onBack: () -> Unit, onStart: () -> Unit) {
    OceanBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            ScreenHeader("Expedition Prep", zone.name, onBack)
            ResourceStrip(store)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
            ) {
                GamePanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssetImage(
                            if (store.explorerBoat) R.drawable.boat_upgraded else R.drawable.boat_small,
                            Modifier.size(120.dp, 82.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (store.explorerBoat) "Explorer Boat" else "Small Fishing Boat",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text("Hull ${store.maxHull - store.hullDamage}/${store.maxHull}", style = MaterialTheme.typography.bodyMedium)
                            Text("Cargo ${store.cargoCapacity} units", style = MaterialTheme.typography.bodyMedium)
                            Text("Speed ${(store.speed * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                SectionTitle("Equipped tackle")
                GearSlot.entries.forEach { slot ->
                    val level = store.gearLevels[slot] ?: 0
                    val item = GameData.gear[slot]!![level]
                    GamePanel(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AssetImage(item.image, Modifier.size(64.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(slot.title, style = MaterialTheme.typography.labelMedium)
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                Text("Tier ${level + 1} bonus", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                SectionTitle("Expedition target")
                GamePanel(Modifier.fillMaxWidth()) {
                    Text(GameData.objectives[(store.expeditions + zone.danger) % GameData.objectives.size], style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Return safely to keep the whole haul. An emergency tow saves only half.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            GameButton(
                "CAST OFF",
                Modifier.fillMaxWidth().padding(14.dp),
                gold = true,
                onClick = onStart,
            )
        }
    }
}

@Composable
private fun DailyRewardDialog(store: GameStore, onClose: () -> Unit) {
    var claimed by remember { mutableStateOf<DailyReward?>(null) }
    val day = store.nextDailyDay
    val today = GameData.dailyRewards[(day - 1).coerceIn(0, GameData.dailyRewards.lastIndex)]
    Box(Modifier.fillMaxSize().background(Color(0xEE021B2E)), contentAlignment = Alignment.Center) {
        GamePanel(Modifier.fillMaxWidth().padding(22.dp), accent = OceanColors.Gold.copy(.6f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("DAILY REWARD", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Sail back every day to grow your streak.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GameData.dailyRewards.forEach { reward ->
                        DailyRewardSlot(
                            day = reward.day,
                            current = reward.day == day && claimed == null,
                            done = reward.day < day || claimed != null && reward.day == day,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (claimed == null) {
                    Text(
                        "Day $day reward",
                        style = MaterialTheme.typography.titleMedium.copy(color = OceanColors.Gold),
                    )
                    Spacer(Modifier.height(6.dp))
                    CostLine(coins = today.coins, pearls = today.pearls, materials = today.materials)
                    Spacer(Modifier.height(14.dp))
                    GameButton("CLAIM", Modifier.fillMaxWidth(), gold = true) {
                        claimed = store.claimDailyReward()
                        SoundFx.play(R.raw.treasure_chest_open)
                    }
                } else {
                    Text(
                        "Reward collected!",
                        style = MaterialTheme.typography.titleMedium.copy(color = OceanColors.Leaf),
                    )
                    Spacer(Modifier.height(12.dp))
                    GameButton("NICE", Modifier.fillMaxWidth(), onClick = onClose)
                }
            }
        }
    }
}

@Composable
private fun DailyRewardSlot(day: Int, current: Boolean, done: Boolean) {
    Box(
        Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    current -> OceanColors.Gold.copy(.3f)
                    done -> OceanColors.Leaf.copy(.22f)
                    else -> Color.White.copy(.08f)
                },
            )
            .border(
                1.dp,
                if (current) OceanColors.Gold else Color.White.copy(.2f),
                RoundedCornerShape(10.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$day",
            style = MaterialTheme.typography.labelMedium.copy(
                color = if (done) OceanColors.Leaf else OceanColors.Foam,
            ),
        )
    }
}
