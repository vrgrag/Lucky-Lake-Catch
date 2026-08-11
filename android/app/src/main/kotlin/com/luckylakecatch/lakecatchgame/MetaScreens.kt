package com.luckylakecatch.lakecatchgame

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
private fun MetaFrame(
    title: String,
    subtitle: String,
    store: GameStore,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    OceanBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            ScreenHeader(title, subtitle, onBack)
            ResourceStrip(store)
            Box(Modifier.weight(1f)) { content() }
        }
    }
}

@Composable
fun BaseScreen(store: GameStore, onBack: () -> Unit) {
    val buildings = listOf(
        Building("dock", "Fishing Dock", R.drawable.dock, Icons.Rounded.Anchor, "+1 cargo per level"),
        Building("warehouse", "Warehouse", R.drawable.island_base, Icons.Rounded.Warehouse, "+2 cargo per level"),
        Building("workshop", "Workshop", R.drawable.chest, Icons.Rounded.Build, "10% cheaper crafting"),
        Building("lighthouse", "Lighthouse", R.drawable.lighthouse, Icons.Rounded.Speed, "+2% rare chance"),
    )
    MetaFrame("Island Base", "Permanent upgrades for every expedition", store, onBack) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                GamePanel(Modifier.fillMaxWidth()) {
                    AssetImage(R.drawable.island_base, Modifier.fillMaxWidth().height(150.dp))
                }
                SectionTitle("Buildings")
            }
            items(buildings) { building ->
                val level = store.baseLevels[building.key] ?: 0
                val costs = listOf(450, 1300, 3000, 6500)
                val mats = listOf(4, 10, 20, 35)
                UpgradeCard(
                    image = building.image,
                    title = building.title,
                    description = building.perk,
                    level = level,
                    coinCost = costs.getOrElse(level) { 0 },
                    materialCost = mats.getOrElse(level) { 0 },
                    onUpgrade = {
                        if (store.upgradeBase(building.key)) SoundFx.play(R.raw.upgrade_complete)
                    },
                )
            }
            item { Spacer(Modifier.height(18.dp)) }
        }
    }
}

private data class Building(
    val key: String,
    val title: String,
    val image: Int,
    val icon: ImageVector,
    val perk: String,
)

@Composable
fun BoatScreen(store: GameStore, onBack: () -> Unit) {
    val tracks = listOf(
        Triple("cargo", "Cargo Hold", "Carry four extra units per level"),
        Triple("hull", "Hull Plating", "Adds 35 maximum hull per level"),
        Triple("speed", "Engine", "Sail 13% faster per level"),
        Triple("stability", "Stabilisers", "Reduce damage by 9% per level"),
    )
    MetaFrame("Boatyard", "Go farther before turning home", store, onBack) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                GamePanel(Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AssetImage(
                            if (store.explorerBoat) R.drawable.boat_upgraded else R.drawable.boat_small,
                            Modifier.fillMaxWidth().height(120.dp),
                        )
                        Text(
                            if (store.explorerBoat) "Explorer Boat" else "Small Fishing Boat",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            "Hull ${store.maxHull} • Cargo ${store.cargoCapacity} • Speed ${(store.speed * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
            if (!store.explorerBoat) {
                item {
                    SectionTitle("New hull")
                    GamePanel(Modifier.fillMaxWidth(), OceanColors.Gold.copy(.55f)) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AssetImage(R.drawable.boat_upgraded, Modifier.size(115.dp, 80.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Explorer Boat", style = MaterialTheme.typography.titleLarge)
                                    Text("+40 hull, +4 cargo, +12% speed", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) {
                                    CostLine(coins = 12000, pearls = 10)
                                }
                                GameButton("BUY", Modifier.width(90.dp), gold = true) {
                                    if (store.buyExplorerBoat()) SoundFx.play(R.raw.upgrade_complete)
                                }
                            }
                        }
                    }
                }
            }
            item { SectionTitle("Upgrades") }
            items(tracks) { (key, title, desc) ->
                val level = store.boatLevels[key] ?: 0
                val costs = listOf(600, 1600, 3600, 7400)
                UpgradeCard(
                    image = when (key) {
                        "cargo" -> R.drawable.chest
                        "hull" -> R.drawable.boat_small
                        "speed" -> R.drawable.buoy
                        else -> R.drawable.buoy
                    },
                    title = title,
                    description = desc,
                    level = level,
                    coinCost = costs.getOrElse(level) { 0 },
                    onUpgrade = {
                        if (store.upgradeBoat(key)) SoundFx.play(R.raw.upgrade_complete)
                    },
                )
            }
            item { Spacer(Modifier.height(18.dp)) }
        }
    }
}

@Composable
private fun UpgradeCard(
    image: Int,
    title: String,
    description: String,
    level: Int,
    coinCost: Int,
    materialCost: Int = 0,
    onUpgrade: () -> Unit,
) {
    val maxed = level >= 4
    GamePanel(Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssetImage(image, Modifier.size(65.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(description, style = MaterialTheme.typography.bodyMedium)
                    Text("Level $level/4", color = OceanColors.Gold)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (maxed) Text("MAX LEVEL", color = OceanColors.Leaf)
                    else CostLine(coins = coinCost, materials = materialCost)
                }
                if (!maxed) GameButton("UPGRADE", Modifier.width(126.dp), onClick = onUpgrade)
            }
        }
    }
}

@Composable
fun CollectionScreen(store: GameStore, onBack: () -> Unit) {
    MetaFrame("Fish Collection", "${store.discovered}/${GameData.fish.size} species discovered", store, onBack) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(GameData.fish) { fish ->
                val count = store.caught[fish.id] ?: 0
                GamePanel(
                    Modifier.fillMaxWidth(),
                    accent = if (count > 0) fish.rarity.color.copy(.5f) else Color.White.copy(.12f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssetImage(
                            fish.image,
                            Modifier.size(86.dp, 58.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (count > 0) fish.name else "Unknown Species", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (count > 0) "${fish.rarity.label} • Caught $count" else "Keep exploring to discover it",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (count > 0) fish.rarity.color else Color.Gray,
                                ),
                            )
                        }
                        if (count > 0) Text("${fish.value}", color = OceanColors.Gold)
                    }
                }
            }
            item { Spacer(Modifier.height(18.dp)) }
        }
    }
}

@Composable
fun TreasuresScreen(store: GameStore, onBack: () -> Unit) {
    val names = listOf(
        "Tidecaller Compass", "Coral Crown Shard", "Drowned Bell", "Kraken Seal",
        "Pearl Diver Medallion", "Storm Glass", "Sunken Astrolabe", "Leviathan Scale",
    )
    MetaFrame("Treasures", "Rare finds recovered from the deep", store, onBack) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            item {
                GamePanel(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        LootStat(R.drawable.chest, store.chests, "Chests")
                        LootStat(R.drawable.artifact, store.artifacts, "Artifacts")
                        LootStat(R.drawable.pearl, store.pearls, "Pearls")
                    }
                }
                SectionTitle("Artifact archive")
            }
            items(names) { name ->
                val index = names.indexOf(name)
                val unlocked = index < store.artifacts
                GamePanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssetImage(
                            R.drawable.artifact,
                            Modifier.size(60.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(if (unlocked) name else "Undiscovered Artifact", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (unlocked) "Recovered and preserved at the island base."
                                else "Search deep zones and sunken chests.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InventoryScreen(store: GameStore, onBack: () -> Unit) {
    MetaFrame("Inventory", "Permanent resources stored at your base", store, onBack) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SectionTitle("Resources") }
            item { InventoryLine(R.drawable.coin_3, "Gold Coins", store.coins, "Used for boats, tackle and buildings") }
            item { InventoryLine(R.drawable.pearl, "Rare Pearls", store.pearls, "Required by advanced equipment") }
            item { InventoryLine(R.drawable.rock_4, "Salvage Materials", store.materials, "Used in the workshop and base") }
            item { InventoryLine(R.drawable.artifact, "Ancient Artifacts", store.artifacts, "Unlock legendary upgrades") }
            item { SectionTitle("Supplies") }
            item { InventoryLine(R.drawable.chest, "Repair Kits", store.consumables["repair"] ?: 0, "Emergency hull repair") }
            item { InventoryLine(R.drawable.lure_2, "Bait Boosts", store.consumables["bait"] ?: 0, "Raises rare catch chance") }
            item { InventoryLine(R.drawable.buoy, "Sonar Buoys", store.consumables["sonar"] ?: 0, "Reveals more treasure") }
        }
    }
}

@Composable
fun CraftScreen(store: GameStore, onBack: () -> Unit) {
    val recipes = listOf(
        Recipe("repair", "Repair Kit", R.drawable.chest, 8, "Restores the hull in an emergency"),
        Recipe("bait", "Bait Boost", R.drawable.lure_2, 12, "Raises rare fish chance"),
        Recipe("sonar", "Sonar Buoy", R.drawable.buoy, 16, "Reveals extra treasure"),
    )
    MetaFrame("Workshop", "Turn expedition salvage into useful supplies", store, onBack) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                GamePanel(Modifier.fillMaxWidth()) {
                    Text(
                        "Workshop level ${store.baseLevels["workshop"] ?: 0} • " +
                            "${(store.baseLevels["workshop"] ?: 0) * 10}% crafting discount",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                SectionTitle("Recipes")
            }
            items(recipes) { recipe ->
                GamePanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssetImage(recipe.image, Modifier.size(70.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(recipe.title, style = MaterialTheme.typography.titleMedium)
                            Text(recipe.description, style = MaterialTheme.typography.bodyMedium)
                            Text("Owned ${store.consumables[recipe.key] ?: 0}", color = OceanColors.Gold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CostLine(materials = recipe.cost)
                            Spacer(Modifier.height(5.dp))
                            GameButton("CRAFT", Modifier.width(95.dp).height(44.dp)) {
                                if (store.craftItem(recipe.key, recipe.cost)) SoundFx.play(R.raw.upgrade_complete)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShopScreen(store: GameStore, onBack: () -> Unit) {
    val items = listOf(
        Recipe("repair", "Repair Kit", R.drawable.chest, 180, "Emergency hull repair"),
        Recipe("bait", "Bait Boost", R.drawable.lure_2, 240, "More rare fish"),
        Recipe("sonar", "Sonar Buoy", R.drawable.buoy, 300, "More treasure"),
    )
    MetaFrame("Fishing Shop", "Tackle and supplies for the next run", store, onBack) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SectionTitle("Tackle upgrades") }
            items(GearSlot.entries) { slot ->
                val level = store.gearLevels[slot] ?: 0
                val next = GameData.gear[slot]!!.getOrNull(level + 1)
                GamePanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val current = GameData.gear[slot]!![level]
                        AssetImage(next?.image ?: current.image, Modifier.size(72.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(slot.title, style = MaterialTheme.typography.labelMedium)
                            Text(next?.name ?: current.name, style = MaterialTheme.typography.titleMedium)
                            if (next == null) Text("MAX TIER", color = OceanColors.Leaf)
                            else CostLine(coins = next.coins, pearls = next.pearls)
                        }
                        if (next != null) {
                            GameButton("BUY", Modifier.width(86.dp).height(44.dp), gold = true) {
                                if (store.buyGear(slot)) SoundFx.play(R.raw.upgrade_complete)
                            }
                        }
                    }
                }
            }
            item { SectionTitle("Supplies") }
            items(items) { item ->
                GamePanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssetImage(item.image, Modifier.size(62.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.description, style = MaterialTheme.typography.bodyMedium)
                            Text("Owned ${store.consumables[item.key] ?: 0}", color = OceanColors.Gold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CostLine(coins = item.cost)
                            Spacer(Modifier.height(4.dp))
                            GameButton("BUY", Modifier.width(86.dp).height(42.dp), gold = true) {
                                if (store.buyItem(item.key, item.cost)) SoundFx.play(R.raw.resource_collection)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(18.dp)) }
        }
    }
}

private data class Recipe(
    val key: String,
    val title: String,
    val image: Int,
    val cost: Int,
    val description: String,
)

@Composable
private fun InventoryLine(image: Int, title: String, amount: Int, description: String) {
    GamePanel(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AssetImage(image, Modifier.size(62.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodyMedium)
            }
            Text("$amount", style = MaterialTheme.typography.headlineMedium.copy(color = OceanColors.Gold))
        }
    }
}

@Composable
private fun LootStat(image: Int, amount: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AssetImage(image, Modifier.size(52.dp))
        Text("$amount", style = MaterialTheme.typography.titleLarge.copy(color = OceanColors.Gold))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
