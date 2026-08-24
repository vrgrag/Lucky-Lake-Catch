package com.luckylakecatch.lakecatchgame

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

class GameStore(context: Context) {
    private val prefs = context.getSharedPreferences("lucky_lake_save_v1", Context.MODE_PRIVATE)

    var coins by mutableIntStateOf(prefs.getInt("coins", 120))
        private set
    var pearls by mutableIntStateOf(prefs.getInt("pearls", 0))
        private set
    var materials by mutableIntStateOf(prefs.getInt("materials", 0))
        private set
    var artifacts by mutableIntStateOf(prefs.getInt("artifacts", 0))
        private set
    var hullDamage by mutableIntStateOf(prefs.getInt("hullDamage", 0))
        private set
    var explorerBoat by mutableStateOf(prefs.getBoolean("explorerBoat", false))
        private set
    var selectedZone by mutableStateOf(prefs.getString("selectedZone", "calm_lake") ?: "calm_lake")
    var soundEnabled by mutableStateOf(prefs.getBoolean("sound", true))
    var musicEnabled by mutableStateOf(prefs.getBoolean("music", true))
    var vibrationEnabled by mutableStateOf(prefs.getBoolean("vibration", true))
    var graphicsQuality by mutableIntStateOf(prefs.getInt("graphics", 2))
    var expeditions by mutableIntStateOf(prefs.getInt("expeditions", 0))
        private set
    var bestDistance by mutableIntStateOf(prefs.getInt("bestDistance", 0))
        private set
    var chests by mutableIntStateOf(prefs.getInt("chests", 0))
        private set
    var lastDailyClaim by mutableLongStateOf(prefs.getLong("lastDailyClaim", -1L))
        private set
    var dailyStreak by mutableIntStateOf(prefs.getInt("dailyStreak", 0))
        private set

    val unlockedZones = mutableStateMapOf<String, Boolean>()
    val gearLevels = mutableStateMapOf<GearSlot, Int>()
    val boatLevels = mutableStateMapOf<String, Int>()
    val baseLevels = mutableStateMapOf<String, Int>()
    val caught = mutableStateMapOf<String, Int>()
    val consumables = mutableStateMapOf<String, Int>()

    init {
        val unlocked = prefs.getStringSet("zones", setOf("calm_lake")) ?: setOf("calm_lake")
        GameData.zones.forEach { unlockedZones[it.id] = it.id in unlocked }
        GearSlot.entries.forEach { gearLevels[it] = prefs.getInt("gear_${it.name}", 0) }
        listOf("cargo", "hull", "speed", "stability").forEach {
            boatLevels[it] = prefs.getInt("boat_$it", 0)
        }
        listOf("dock", "warehouse", "workshop", "lighthouse").forEach {
            baseLevels[it] = prefs.getInt("base_$it", 0)
        }
        val catches = prefs.getString("caught", "{}") ?: "{}"
        runCatching {
            val json = JSONObject(catches)
            json.keys().forEach { caught[it] = json.getInt(it) }
        }
        listOf("repair", "bait", "sonar").forEach {
            consumables[it] = prefs.getInt("item_$it", 0)
        }
    }

    val cargoCapacity: Int
        get() = 10 + (boatLevels["cargo"] ?: 0) * 4 +
            (baseLevels["warehouse"] ?: 0) * 2 + if (explorerBoat) 4 else 0

    val maxHull: Int
        get() = 100 + (boatLevels["hull"] ?: 0) * 35 + if (explorerBoat) 40 else 0

    val speed: Float
        get() = 1f + (boatLevels["speed"] ?: 0) * .13f + if (explorerBoat) .12f else 0f

    val damageReduction: Float
        get() = ((boatLevels["stability"] ?: 0) * .09f + if (explorerBoat) .06f else 0f)
            .coerceAtMost(.55f)

    val rareBonus: Float
        get() = (GameData.gear[GearSlot.FLOAT]!![gearLevels[GearSlot.FLOAT] ?: 0].bonus) +
            (baseLevels["lighthouse"] ?: 0) * .02f

    val valueMultiplier: Float
        get() = GameData.gear[GearSlot.LURE]!![gearLevels[GearSlot.LURE] ?: 0].bonus

    val rodMultiplier: Float
        get() = GameData.gear[GearSlot.ROD]!![gearLevels[GearSlot.ROD] ?: 0].bonus

    val discovered: Int get() = caught.size

    /** Coarse day counter (UTC based) — good enough for a login-streak, no calendar edge cases. */
    private val todayIndex: Long get() = System.currentTimeMillis() / 86_400_000L

    val dailyRewardAvailable: Boolean get() = lastDailyClaim != todayIndex

    val nextDailyDay: Int
        get() = if (lastDailyClaim == todayIndex - 1) (dailyStreak % GameData.dailyRewards.size) + 1 else 1

    fun canSpend(c: Int = 0, p: Int = 0, m: Int = 0, a: Int = 0) =
        coins >= c && pearls >= p && materials >= m && artifacts >= a

    fun spend(c: Int = 0, p: Int = 0, m: Int = 0, a: Int = 0): Boolean {
        if (!canSpend(c, p, m, a)) return false
        coins -= c
        pearls -= p
        materials -= m
        artifacts -= a
        save()
        return true
    }

    fun unlock(zone: Zone): Boolean {
        if (!spend(c = zone.unlockCost)) return false
        unlockedZones[zone.id] = true
        selectedZone = zone.id
        save()
        return true
    }

    fun buyGear(slot: GearSlot): Boolean {
        val current = gearLevels[slot] ?: 0
        val next = GameData.gear[slot]!!.getOrNull(current + 1) ?: return false
        if (!spend(c = next.coins, p = next.pearls)) return false
        gearLevels[slot] = current + 1
        save()
        return true
    }

    fun upgradeBoat(key: String): Boolean {
        val level = boatLevels[key] ?: 0
        if (level >= 4) return false
        val costs = listOf(600, 1600, 3600, 7400)
        if (!spend(c = costs[level])) return false
        boatLevels[key] = level + 1
        save()
        return true
    }

    fun upgradeBase(key: String): Boolean {
        val level = baseLevels[key] ?: 0
        if (level >= 4) return false
        val coinCosts = listOf(450, 1300, 3000, 6500)
        val materialCosts = listOf(4, 10, 20, 35)
        if (!spend(c = coinCosts[level], m = materialCosts[level])) return false
        baseLevels[key] = level + 1
        save()
        return true
    }

    fun buyExplorerBoat(): Boolean {
        if (explorerBoat || !spend(c = 12000, p = 10, a = 2)) return false
        explorerBoat = true
        save()
        return true
    }

    fun repair(): Boolean {
        val cost = hullDamage * 3
        if (hullDamage == 0 || !spend(c = cost)) return false
        hullDamage = 0
        save()
        return true
    }

    fun buyItem(key: String, price: Int): Boolean {
        if (!spend(c = price)) return false
        consumables[key] = (consumables[key] ?: 0) + 1
        save()
        return true
    }

    fun craftItem(key: String, cost: Int): Boolean {
        val discount = (baseLevels["workshop"] ?: 0) * .1f
        val finalCost = (cost * (1f - discount)).toInt().coerceAtLeast(1)
        if (!spend(m = finalCost)) return false
        consumables[key] = (consumables[key] ?: 0) + 1
        save()
        return true
    }

    fun bank(result: ExpeditionLoot) {
        coins += result.coins
        pearls += result.pearls
        materials += result.materials
        artifacts += result.artifacts
        result.fish.forEach { (id, amount) -> caught[id] = (caught[id] ?: 0) + amount }
        expeditions++
        bestDistance = maxOf(bestDistance, result.distance)
        if (result.emergency) hullDamage = (maxHull * .4f).toInt()
        save()
    }

    fun addChest() {
        chests++
        save()
    }

    fun claimDailyReward(): DailyReward? {
        if (!dailyRewardAvailable) return null
        val day = nextDailyDay
        val reward = GameData.dailyRewards[(day - 1).coerceIn(0, GameData.dailyRewards.lastIndex)]
        coins += reward.coins
        pearls += reward.pearls
        materials += reward.materials
        dailyStreak = day
        lastDailyClaim = todayIndex
        save()
        return reward
    }

    fun updateSettings(sound: Boolean? = null, music: Boolean? = null, vibration: Boolean? = null, graphics: Int? = null) {
        sound?.let { soundEnabled = it }
        music?.let { musicEnabled = it }
        vibration?.let { vibrationEnabled = it }
        graphics?.let { graphicsQuality = it.coerceIn(0, 2) }
        save()
    }

    fun save() {
        val catches = JSONObject()
        caught.forEach { (key, value) -> catches.put(key, value) }
        prefs.edit()
            .putInt("coins", coins)
            .putInt("pearls", pearls)
            .putInt("materials", materials)
            .putInt("artifacts", artifacts)
            .putInt("hullDamage", hullDamage)
            .putBoolean("explorerBoat", explorerBoat)
            .putString("selectedZone", selectedZone)
            .putBoolean("sound", soundEnabled)
            .putBoolean("music", musicEnabled)
            .putBoolean("vibration", vibrationEnabled)
            .putInt("graphics", graphicsQuality)
            .putInt("expeditions", expeditions)
            .putInt("bestDistance", bestDistance)
            .putInt("chests", chests)
            .putLong("lastDailyClaim", lastDailyClaim)
            .putInt("dailyStreak", dailyStreak)
            .putStringSet("zones", unlockedZones.filterValues { it }.keys)
            .putString("caught", catches.toString())
            .also { editor ->
                gearLevels.forEach { (key, value) -> editor.putInt("gear_${key.name}", value) }
                boatLevels.forEach { (key, value) -> editor.putInt("boat_$key", value) }
                baseLevels.forEach { (key, value) -> editor.putInt("base_$key", value) }
                consumables.forEach { (key, value) -> editor.putInt("item_$key", value) }
            }
            .apply()
    }
}
