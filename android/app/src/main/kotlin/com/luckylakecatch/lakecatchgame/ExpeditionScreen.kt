package com.luckylakecatch.lakecatchgame

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

// Boat is drawn from the side (landscape sprite), so it reads as sailing across
// the screen instead of the tilted top-down art.
private val BOAT_WIDTH = 150.dp
private val BOAT_HEIGHT = 90.dp

/** Vertical centre of the boat as a fraction of the screen height. */
private const val BOAT_ANCHOR = .74f
private const val BOAT_HIT_Y = .06f
private const val BOAT_HIT_X = .15f

private enum class EntityType { FISH, COIN, PEARL, MATERIAL, CHEST, ROCK, SHARK, WHIRLPOOL, STORM }

private class Entity(
    val type: EntityType,
    val image: Int,
    x: Float,
    y: Float = -.14f,
) {
    var x by mutableFloatStateOf(x)
    var y by mutableFloatStateOf(y)
}

@Composable
fun ExpeditionScreen(
    store: GameStore,
    zone: Zone,
    onExit: (ExpeditionLoot) -> Unit,
) {
    val entities = remember { mutableStateListOf<Entity>() }
    val catches = remember { mutableStateMapOf<String, Int>() }
    var boatX by remember { mutableFloatStateOf(.5f) }
    var boatTilt by remember { mutableFloatStateOf(0f) }
    var hull by remember { mutableFloatStateOf((store.maxHull - store.hullDamage).toFloat()) }
    var cargo by remember { mutableIntStateOf(0) }
    var coins by remember { mutableIntStateOf(0) }
    var pearls by remember { mutableIntStateOf(0) }
    var materials by remember { mutableIntStateOf(0) }
    var artifacts by remember { mutableIntStateOf(0) }
    var runChests by remember { mutableIntStateOf(0) }
    var distance by remember { mutableFloatStateOf(0f) }
    var fishing by remember { mutableStateOf<Fish?>(null) }
    var paused by remember { mutableStateOf(false) }
    var confirmReturn by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf("") }
    var toastTicks by remember { mutableIntStateOf(0) }
    var spawnTicks by remember { mutableIntStateOf(0) }
    var riskLevel by remember { mutableIntStateOf(0) }
    var rewardBoost by remember { mutableFloatStateOf(0f) }
    var safeBias by remember { mutableFloatStateOf(0f) }
    var combo by remember { mutableIntStateOf(0) }
    var boostCharge by remember { mutableFloatStateOf(1f) }
    var boostTicks by remember { mutableIntStateOf(0) }
    var nextFork by remember { mutableFloatStateOf(120f) }
    var forkOpen by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    val objective = remember { GameData.objectives[(store.expeditions + zone.danger) % GameData.objectives.size] }

    fun objectiveDone(): Boolean = when (objective) {
        "Catch 4 fish" -> catches.values.sum() >= 4
        "Sail past 300 m" -> distance >= 300
        "Bring home a treasure chest" -> runChests > 0
        "Collect 3 salvage pieces" -> materials >= 3
        else -> catches.keys.any { GameData.fishById[it]?.rarity in setOf(Rarity.RARE, Rarity.LEGENDARY) }
    }

    fun runMultiplier(): Float =
        zone.multiplier * (1f + rewardBoost) * (1f + combo.coerceAtMost(12) * .03f)

    fun result(emergency: Boolean): ExpeditionLoot {
        val keep = if (emergency) .5f else 1f
        val done = objectiveDone()
        val bonus = if (done && !emergency) (140 * runMultiplier()).toInt() else 0
        return ExpeditionLoot(
            coins = (coins * keep).toInt() + bonus,
            pearls = (pearls * keep).toInt(),
            materials = (materials * keep).toInt(),
            artifacts = (artifacts * keep).toInt(),
            fish = catches.mapValues { (_, count) -> (count * keep).toInt() }.filterValues { it > 0 },
            distance = distance.toInt(),
            emergency = emergency,
            objectiveDone = done,
        )
    }

    fun finish(emergency: Boolean) {
        if (finished) return
        finished = true
        paused = true
        onExit(result(emergency))
    }

    LaunchedEffect(Unit) {
        while (!finished) {
            delay(40)
            if (!SoundFx.foreground || paused || fishing != null || confirmReturn || forkOpen) continue
            boostCharge = (boostCharge + .0038f).coerceAtMost(1f)
            if (boostTicks > 0) boostTicks--
            val boostSpeed = if (boostTicks > 0) 2.1f else 1f
            boatTilt *= .84f
            distance += .33f * store.speed * boostSpeed
            spawnTicks++
            if (distance >= nextFork) {
                paused = true
                forkOpen = true
                nextFork += 135f + riskLevel * 12f
                continue
            }
            if (toastTicks > 0) {
                toastTicks--
                if (toastTicks == 0) toast = ""
            }
            if (spawnTicks >= (20 - zone.danger - riskLevel).coerceAtLeast(7)) {
                spawnTicks = 0
                entities += randomEntity(zone, riskLevel, safeBias)
            }
            val iterator = entities.iterator()
            while (iterator.hasNext()) {
                val entity = iterator.next()
                entity.y += .012f * store.speed * boostSpeed
                if (entity.type == EntityType.SHARK) {
                    entity.x += (boatX - entity.x) * .012f
                }
                if (entity.y > 1.15f) {
                    iterator.remove()
                    continue
                }
                if (abs(entity.y - BOAT_ANCHOR) < BOAT_HIT_Y &&
                    abs(entity.x - boatX) < BOAT_HIT_X
                ) {
                    when (entity.type) {
                        EntityType.FISH -> {
                            if (cargo < store.cargoCapacity) {
                                fishing = rollFish(zone, store.rareBonus + riskLevel * .035f)
                                paused = true
                                SoundFx.play(R.raw.fishing_cast)
                            } else {
                                toast = "Cargo hold is full"
                                toastTicks = 45
                            }
                        }
                        EntityType.COIN -> {
                            combo = (combo + 1).coerceAtMost(12)
                            coins += (25 * runMultiplier() * store.valueMultiplier).toInt()
                            SoundFx.play(R.raw.resource_collection, .7f)
                        }
                        EntityType.PEARL -> {
                            if (cargo < store.cargoCapacity) {
                                pearls++
                                cargo++
                                combo = (combo + 2).coerceAtMost(12)
                                SoundFx.play(R.raw.rare_catch)
                            }
                        }
                        EntityType.MATERIAL -> {
                            if (cargo < store.cargoCapacity) {
                                materials++
                                cargo++
                                combo = (combo + 1).coerceAtMost(12)
                                SoundFx.play(R.raw.resource_collection)
                            }
                        }
                        EntityType.CHEST -> {
                            if (cargo + 2 <= store.cargoCapacity) {
                                coins += (110 * runMultiplier()).toInt()
                                materials += 2
                                if (Random.nextFloat() < .45f) pearls++
                                if (Random.nextFloat() < .15f) artifacts++
                                cargo += 2
                                runChests++
                                combo = (combo + 3).coerceAtMost(12)
                                store.addChest()
                                toast = "Treasure chest opened!"
                                toastTicks = 55
                                SoundFx.play(R.raw.treasure_chest_open)
                            }
                        }
                        EntityType.ROCK, EntityType.SHARK, EntityType.WHIRLPOOL, EntityType.STORM -> {
                            if (boostTicks > 0) {
                                combo = (combo + 2).coerceAtMost(12)
                                coins += (12 * runMultiplier()).toInt()
                                toast = "Perfect dodge! Combo x$combo"
                                toastTicks = 34
                                SoundFx.vibrate()
                            } else {
                                val baseDamage = when (entity.type) {
                                    EntityType.ROCK -> 13f
                                    EntityType.SHARK -> 18f
                                    EntityType.WHIRLPOOL -> 20f
                                    else -> 16f
                                }
                                hull -= baseDamage * (1f + riskLevel * .12f) *
                                    (1f - store.damageReduction)
                                combo = 0
                                SoundFx.vibrate(true)
                                if (entity.type == EntityType.STORM) SoundFx.play(R.raw.storm_warning)
                                toast = "Hull damaged — combo lost!"
                                toastTicks = 36
                                if (hull <= 0f) finish(true)
                            }
                        }
                    }
                    iterator.remove()
                }
            }
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(OceanColors.Ocean)
            // Steering works anywhere on the water, not only on the hull itself.
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    boatX = (boatX + drag.x / size.width).coerceIn(.12f, .88f)
                    boatTilt = (boatTilt + drag.x * .06f).coerceIn(-9f, 9f)
                }
            },
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        Image(
            painterResource(zone.background),
            null,
            Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x1000CFFF), Color(0x3300162A))),
            ),
        )

        entities.forEach { entity ->
            val size = when (entity.type) {
                EntityType.WHIRLPOOL, EntityType.STORM -> 116.dp
                EntityType.SHARK -> 94.dp
                EntityType.CHEST -> 70.dp
                else -> 58.dp
            }
            AssetImage(
                entity.image,
                Modifier
                    .size(size)
                    .offset {
                        IntOffset(
                            (entity.x * widthPx - size.toPx() / 2).roundToInt(),
                            (entity.y * heightPx - size.toPx() / 2).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        if (entity.type == EntityType.WHIRLPOOL) rotationZ = distance * 2f
                    },
            )
        }

        AssetImage(
            if (store.explorerBoat) R.drawable.boat_upgraded else R.drawable.boat_small,
            Modifier
                .size(BOAT_WIDTH, BOAT_HEIGHT)
                .offset {
                    IntOffset(
                        (boatX * widthPx - BOAT_WIDTH.toPx() / 2f).roundToInt(),
                        (heightPx * BOAT_ANCHOR - BOAT_HEIGHT.toPx() / 2f).roundToInt(),
                    )
                }
                .graphicsLayer { rotationZ = boatTilt },
        )

        ExpeditionHud(
            hull = hull / store.maxHull,
            hullText = "${hull.toInt().coerceAtLeast(0)}/${store.maxHull}",
            cargo = cargo.toFloat() / store.cargoCapacity,
            cargoText = "$cargo/${store.cargoCapacity}",
            distance = distance.toInt(),
            coins = coins,
            multiplier = runMultiplier(),
            combo = combo,
            riskLevel = riskLevel,
            boostCharge = boostCharge,
            boosting = boostTicks > 0,
            objective = objective,
            objectiveDone = objectiveDone(),
            toast = toast,
            onBoost = {
                if (boostCharge >= 1f) {
                    boostCharge = 0f
                    boostTicks = 28
                    SoundFx.play(R.raw.boat_movement, .75f)
                    SoundFx.vibrate(true)
                }
            },
            onReturn = { paused = true; confirmReturn = true },
        )

        fishing?.let { fish ->
            FishingGame(
                fish = fish,
                rodBonus = store.rodMultiplier,
                reward = (fish.value * runMultiplier() * (1f + distance / 500f) *
                    store.valueMultiplier).toInt(),
                onFinish = { caughtFish, damage ->
                    if (caughtFish != null && cargo + caughtFish.cargo <= store.cargoCapacity) {
                        val value = (caughtFish.value * runMultiplier() *
                            (1f + distance / 500f) * store.valueMultiplier).toInt()
                        coins += value
                        cargo += caughtFish.cargo
                        combo = (combo + 2).coerceAtMost(12)
                        catches[caughtFish.id] = (catches[caughtFish.id] ?: 0) + 1
                        SoundFx.play(
                            if (caughtFish.rarity >= Rarity.RARE) R.raw.rare_catch else R.raw.fish_catch,
                        )
                    }
                    if (damage > 0) {
                        hull -= damage * (1f - store.damageReduction)
                        if (hull <= 0) finish(true)
                    }
                    fishing = null
                    paused = false
                },
            )
        }

        if (forkOpen) {
            RouteChoice(
                riskLevel = riskLevel,
                multiplier = runMultiplier(),
                onSafe = {
                    hull = min(store.maxHull.toFloat(), hull + store.maxHull * .16f)
                    safeBias = (safeBias + .08f).coerceAtMost(.3f)
                    rewardBoost += .06f
                    toast = "Sheltered current: hull restored"
                    toastTicks = 45
                    forkOpen = false
                    paused = false
                },
                onDeep = {
                    riskLevel++
                    rewardBoost += .32f
                    entities += Entity(EntityType.FISH, R.drawable.float_4, .3f, -.08f)
                    entities += Entity(EntityType.CHEST, R.drawable.chest_sunken, .7f, -.18f)
                    toast = "Deep current: richer water ahead"
                    toastTicks = 45
                    forkOpen = false
                    paused = false
                },
                onStorm = {
                    riskLevel += 2
                    rewardBoost += .62f
                    entities += Entity(EntityType.CHEST, R.drawable.chest_sunken, .5f, -.08f)
                    entities += Entity(EntityType.STORM, R.drawable.storm_cloud, .28f, -.25f)
                    entities += Entity(EntityType.STORM, R.drawable.storm_cloud, .72f, -.4f)
                    toast = "Storm channel: maximum reward"
                    toastTicks = 50
                    SoundFx.play(R.raw.storm_warning)
                    forkOpen = false
                    paused = false
                },
            )
        }

        if (confirmReturn) {
            ConfirmReturn(
                coins = coins,
                cargo = cargo,
                multiplier = runMultiplier(),
                riskLevel = riskLevel,
                onContinue = { confirmReturn = false; paused = false },
                onReturn = { finish(false) },
            )
        }
    }
}

private fun randomEntity(zone: Zone, riskLevel: Int, safeBias: Float): Entity {
    val roll = Random.nextFloat()
    val hazard = (zone.danger * .045f + riskLevel * .035f - safeBias).coerceIn(0f, .38f)
    val treasure = (riskLevel * .012f).coerceAtMost(.08f)
    val type = when {
        roll < .24f -> EntityType.FISH
        roll < .43f -> EntityType.COIN
        roll < .53f -> EntityType.MATERIAL
        roll < .57f + zone.rareChance * .2f -> EntityType.PEARL
        roll < .62f + treasure -> EntityType.CHEST
        roll < .62f + treasure + hazard -> EntityType.ROCK
        roll < .62f + treasure + hazard * 1.55f -> EntityType.SHARK
        roll < .62f + treasure + hazard * 1.9f && zone.danger + riskLevel >= 2 -> EntityType.WHIRLPOOL
        roll < .62f + treasure + hazard * 2.2f && zone.danger + riskLevel >= 4 -> EntityType.STORM
        else -> EntityType.COIN
    }
    val image = when (type) {
        EntityType.FISH -> R.drawable.float_1
        EntityType.COIN -> R.drawable.coin_2
        EntityType.PEARL -> R.drawable.pearl
        EntityType.MATERIAL -> R.drawable.rock_4
        EntityType.CHEST -> if (Random.nextBoolean()) R.drawable.chest else R.drawable.chest_sunken
        EntityType.ROCK -> listOf(R.drawable.coral_1, R.drawable.coral_2, R.drawable.rock_1, R.drawable.rock_3).random()
        EntityType.SHARK -> if (zone.danger >= 6) R.drawable.sea_monster else R.drawable.shark
        EntityType.WHIRLPOOL -> R.drawable.whirlpool
        EntityType.STORM -> R.drawable.storm_cloud
    }
    return Entity(type, image, Random.nextFloat().coerceIn(.12f, .88f))
}

private fun rollFish(zone: Zone, bonus: Float): Fish {
    val pool = zone.fishIds.mapNotNull(GameData.fishById::get)
    val rare = pool.filter { it.rarity >= Rarity.RARE }
    val common = pool.filter { it.rarity < Rarity.RARE }
    val choice = if (Random.nextFloat() < zone.rareChance + bonus && rare.isNotEmpty()) rare else common.ifEmpty { pool }
    return choice.random()
}

@Composable
private fun ExpeditionHud(
    hull: Float,
    hullText: String,
    cargo: Float,
    cargoText: String,
    distance: Int,
    coins: Int,
    multiplier: Float,
    combo: Int,
    riskLevel: Int,
    boostCharge: Float,
    boosting: Boolean,
    objective: String,
    objectiveDone: Boolean,
    toast: String,
    onBoost: () -> Unit,
    onReturn: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            HudGauge(Icons.Rounded.Shield, hull, hullText, if (hull < .3f) OceanColors.Danger else OceanColors.Leaf, Modifier.weight(1f))
            HudGauge(Icons.Rounded.Inventory2, cargo, cargoText, if (cargo >= 1f) OceanColors.Danger else OceanColors.Gold, Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            HudPill(Icons.Rounded.Anchor, "$distance m")
            Spacer(Modifier.width(6.dp))
            HudPill(Icons.Rounded.Paid, "$coins")
            Spacer(Modifier.width(6.dp))
            HudPill(Icons.Rounded.Bolt, "x${"%.1f".format(multiplier)}")
        }
        if (combo > 1 || riskLevel > 0) {
            Spacer(Modifier.height(5.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                if (combo > 1) {
                    Text(
                        "CATCH COMBO x$combo",
                        style = MaterialTheme.typography.labelMedium.copy(color = OceanColors.Gold),
                    )
                }
                if (combo > 1 && riskLevel > 0) Spacer(Modifier.width(12.dp))
                if (riskLevel > 0) {
                    Text(
                        "DEPTH RISK $riskLevel",
                        style = MaterialTheme.typography.labelMedium.copy(color = OceanColors.Danger),
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (toast.isNotEmpty()) {
            Text(
                toast,
                style = MaterialTheme.typography.labelLarge.copy(color = OceanColors.Gold),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC021F33))
                    .padding(horizontal = 13.dp, vertical = 7.dp),
            )
            Spacer(Modifier.height(8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                (if (objectiveDone) "✓ " else "⚑ ") + objective,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (objectiveDone) OceanColors.Leaf else OceanColors.Foam,
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color(0xAA021F33))
                    .padding(10.dp),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        if (boostCharge >= 1f || boosting) OceanColors.Aqua.copy(.88f)
                        else Color(0xAA021F33),
                    )
                    .border(1.dp, OceanColors.Aqua.copy(.65f), RoundedCornerShape(15.dp))
                    .clickable(enabled = boostCharge >= 1f) { SoundFx.click(); onBoost() },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Bolt, null, tint = if (boostCharge >= 1f) Color.White else Color.Gray)
                    Text(
                        if (boosting) "DASH!" else "${(boostCharge * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFE07A), Color(0xFFE79B12))))
                    .clickable { SoundFx.click(); onReturn() }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Home, null, tint = Color(0xFF4A2C00))
                    Text("RETURN", style = MaterialTheme.typography.labelMedium.copy(color = Color(0xFF4A2C00)))
                }
            }
        }
    }
}

@Composable
private fun HudGauge(icon: ImageVector, value: Float, text: String, color: Color, modifier: Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0xAA021F33))
            .padding(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(17.dp), tint = color)
        Spacer(Modifier.width(5.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            modifier = Modifier.weight(1f).height(7.dp).clip(CircleShape),
            color = color,
            trackColor = Color.White.copy(.15f),
        )
        Spacer(Modifier.width(5.dp))
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun HudPill(icon: ImageVector, text: String) {
    Row(
        Modifier.clip(RoundedCornerShape(11.dp)).background(Color(0xAA021F33))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(15.dp), tint = OceanColors.Gold)
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium.copy(color = OceanColors.Gold))
    }
}

@Composable
private fun FishingGame(
    fish: Fish,
    rodBonus: Float,
    reward: Int,
    onFinish: (Fish?, Float) -> Unit,
) {
    var stage by remember { mutableIntStateOf(0) } // 0 waiting, 1 bite, 2 reel, 3 decision
    var marker by remember { mutableFloatStateOf(0f) }
    var direction by remember { mutableFloatStateOf(1f) }
    var hits by remember { mutableIntStateOf(0) }
    var target by remember { mutableFloatStateOf(Random.nextFloat().coerceIn(.2f, .8f)) }
    var tension by remember { mutableFloatStateOf(.72f) }
    val targetWidth = (.24f * rodBonus / (1f + fish.difficulty * .12f)).coerceIn(.1f, .38f)

    LaunchedEffect(Unit) {
        delay(Random.nextLong(900, 2200))
        if (stage == 0) {
            stage = 1
            SoundFx.play(R.raw.fish_bite)
            SoundFx.vibrate(true)
            delay((620 * rodBonus).toLong())
            if (stage == 1) onFinish(null, 0f)
        }
    }
    LaunchedEffect(stage) {
        while (stage == 2) {
            delay(16)
            if (!SoundFx.foreground) continue
            marker += direction * (.018f + fish.difficulty * .004f)
            if (marker >= 1f) { marker = 1f; direction = -1f }
            if (marker <= 0f) { marker = 0f; direction = 1f }
            tension += if (abs(marker - target) <= targetWidth / 2f) {
                .006f
            } else {
                -.0045f * (1f + fish.difficulty * .24f)
            }
            tension = tension.coerceIn(0f, 1f)
            if (tension <= 0f) {
                onFinish(null, if (fish.dangerous) 12f + fish.difficulty * 3f else 0f)
            }
        }
    }

    Box(
        Modifier.fillMaxSize().background(Color(0xE8021B2E)).clickable {
            when (stage) {
                0 -> Unit
                1 -> {
                    stage = if (fish.dangerous) 3 else 2
                    SoundFx.vibrate()
                }
                2 -> {
                    if (abs(marker - target) <= targetWidth / 2f) {
                        hits++
                        tension = (tension + .22f).coerceAtMost(1f)
                        target = Random.nextFloat().coerceIn(.18f, .82f)
                        direction *= -1f
                        SoundFx.vibrate()
                        if (hits >= fish.difficulty) onFinish(fish, 0f)
                    } else {
                        onFinish(null, if (fish.dangerous) 15f + fish.difficulty * 3f else 0f)
                    }
                }
                3 -> Unit
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                if (stage < 2) "Something is down there..." else fish.name,
                style = MaterialTheme.typography.headlineMedium,
            )
            if (stage >= 2) Text(fish.rarity.label, color = fish.rarity.color)
            Spacer(Modifier.height(20.dp))
            AssetImage(
                if (stage < 2) R.drawable.float_1 else fish.image,
                Modifier.fillMaxWidth(.72f).height(210.dp),
            )
            Spacer(Modifier.height(20.dp))
            when (stage) {
                0 -> Text("Wait for the bite", style = MaterialTheme.typography.titleMedium)
                1 -> Text(
                    "BITE! TAP NOW",
                    style = MaterialTheme.typography.headlineLarge.copy(color = OceanColors.Gold),
                )
                2 -> {
                    Text("REEL ${hits + 1}/${fish.difficulty} — tap inside green", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("LINE", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(7.dp))
                        LinearProgressIndicator(
                            progress = { tension },
                            modifier = Modifier.weight(1f).height(7.dp).clip(CircleShape),
                            color = if (tension < .3f) OceanColors.Danger else OceanColors.Aqua,
                            trackColor = Color.White.copy(.15f),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    BoxWithConstraints(
                        Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(13.dp))
                            .background(Color(0x66011E33)),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(targetWidth).fillMaxSize()
                                .offset { IntOffset(((target - targetWidth / 2f) * constraints.maxWidth).roundToInt(), 0) }
                                .background(OceanColors.Leaf.copy(.65f)),
                        )
                        Box(
                            Modifier.width(6.dp).fillMaxSize()
                                .offset { IntOffset((marker * constraints.maxWidth).roundToInt(), 0) }
                                .background(OceanColors.Gold),
                        )
                    }
                    if (fish.dangerous) {
                        Spacer(Modifier.height(8.dp))
                        Text("Dangerous catch • $reward coins", color = OceanColors.Danger)
                    }
                }
                else -> {
                    Text(
                        "DANGEROUS CATCH",
                        style = MaterialTheme.typography.headlineMedium.copy(color = OceanColors.Danger),
                    )
                    Text(
                        "Fight for $reward coins, or cut the line with no damage.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GameButton("CUT LINE", Modifier.weight(1f)) { onFinish(null, 0f) }
                        GameButton("FIGHT IT", Modifier.weight(1f), danger = true) {
                            stage = 2
                            tension = .82f
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteChoice(
    riskLevel: Int,
    multiplier: Float,
    onSafe: () -> Unit,
    onDeep: () -> Unit,
    onStorm: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Color(0xEE021B2E)), contentAlignment = Alignment.Center) {
        GamePanel(Modifier.fillMaxWidth().padding(22.dp), accent = OceanColors.Aqua.copy(.55f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("CURRENT FORK", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Choose the next stretch. Deeper routes permanently raise both danger and reward for this run.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Current loot x${"%.1f".format(multiplier)} • Risk $riskLevel",
                    color = OceanColors.Gold,
                )
                Spacer(Modifier.height(14.dp))
                RouteButton(
                    title = "SHELTERED CURRENT",
                    subtitle = "Restore 16% hull • slightly safer • +6% reward",
                    color = OceanColors.Leaf,
                    onClick = onSafe,
                )
                Spacer(Modifier.height(9.dp))
                RouteButton(
                    title = "DEEP CURRENT",
                    subtitle = "+1 risk • +32% reward • fish and chest ahead",
                    color = OceanColors.Aqua,
                    onClick = onDeep,
                )
                if (riskLevel >= 1) {
                    Spacer(Modifier.height(9.dp))
                    RouteButton(
                        title = "STORM CHANNEL",
                        subtitle = "+2 risk • +62% reward • guaranteed rich chest",
                        color = OceanColors.Danger,
                        onClick = onStorm,
                    )
                }
            }
        }
    }
}

@Composable
private fun RouteButton(title: String, subtitle: String, color: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(.16f))
            .border(1.dp, color.copy(.75f), RoundedCornerShape(16.dp))
            .clickable { SoundFx.click(); onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Anchor, null, tint = color)
        Spacer(Modifier.width(9.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(color = color))
            Text(subtitle, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun ConfirmReturn(
    coins: Int,
    cargo: Int,
    multiplier: Float,
    riskLevel: Int,
    onContinue: () -> Unit,
    onReturn: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Color(0xE8021B2E)), contentAlignment = Alignment.Center) {
        GamePanel(Modifier.fillMaxWidth().padding(26.dp), accent = OceanColors.Gold.copy(.5f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Hold Position", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Return now to keep the whole haul, or sail deeper for a larger multiplier.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "$coins coins • $cargo cargo • x${"%.1f".format(multiplier)} loot • risk $riskLevel",
                    color = OceanColors.Gold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                GameButton("KEEP FISHING", Modifier.fillMaxWidth(), onClick = onContinue)
                Spacer(Modifier.height(9.dp))
                GameButton("RETURN TO BASE", Modifier.fillMaxWidth(), gold = true, onClick = onReturn)
            }
        }
    }
}
