package com.luckylakecatch.lakecatchgame

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color

enum class Rarity(val label: String, val color: Color) {
    COMMON("Common", Color(0xFF9FD8EE)),
    UNCOMMON("Uncommon", Color(0xFF4CD07D)),
    RARE("Rare", Color(0xFF3FD0E0)),
    LEGENDARY("Legendary", Color(0xFFFFC53D)),
}

data class Fish(
    val id: String,
    val name: String,
    @DrawableRes val image: Int,
    val rarity: Rarity,
    val value: Int,
    val cargo: Int,
    val difficulty: Int,
    val dangerous: Boolean = false,
)

data class Zone(
    val id: String,
    val name: String,
    val subtitle: String,
    @DrawableRes val background: Int,
    val unlockCost: Int,
    val danger: Int,
    val multiplier: Float,
    val rareChance: Float,
    val fishIds: List<String>,
)

data class Gear(
    val name: String,
    @DrawableRes val image: Int,
    val coins: Int,
    val pearls: Int = 0,
    val bonus: Float,
)

enum class GearSlot(val title: String) { ROD("Rod"), NET("Net"), FLOAT("Float"), LURE("Lure") }

data class ExpeditionLoot(
    val coins: Int,
    val pearls: Int,
    val materials: Int,
    val artifacts: Int,
    val fish: Map<String, Int>,
    val distance: Int,
    val emergency: Boolean,
    val objectiveDone: Boolean,
)

data class DailyReward(
    val day: Int,
    val coins: Int,
    val pearls: Int = 0,
    val materials: Int = 0,
)

object GameData {
    val fish = listOf(
        Fish("bluegill", "Bluegill", R.drawable.fish_common_1, Rarity.COMMON, 12, 1, 1),
        Fish("bass", "Largemouth Bass", R.drawable.fish_common_2, Rarity.COMMON, 19, 1, 1),
        Fish("trout", "Rainbow Trout", R.drawable.fish_common_3, Rarity.COMMON, 16, 1, 1),
        Fish("perch", "Yellow Perch", R.drawable.fish_common_4, Rarity.COMMON, 14, 1, 1),
        Fish("clownfish", "Clownfish", R.drawable.fish_tropical_1, Rarity.UNCOMMON, 34, 1, 2),
        Fish("blue_tang", "Blue Tang", R.drawable.fish_tropical_2, Rarity.UNCOMMON, 42, 1, 2),
        Fish("butterfly", "Butterflyfish", R.drawable.fish_tropical_3, Rarity.UNCOMMON, 38, 1, 2),
        Fish("snapper", "Coral Snapper", R.drawable.fish_tropical_4, Rarity.UNCOMMON, 48, 1, 2),
        Fish("pearl_koi", "Pearl Koi", R.drawable.fish_rare_1, Rarity.RARE, 135, 2, 3),
        Fish("golden_koi", "Golden Koi", R.drawable.fish_rare_2, Rarity.LEGENDARY, 215, 2, 3),
        Fish("frost_koi", "Frost Koi", R.drawable.fish_rare_3, Rarity.RARE, 158, 2, 3),
        Fish("sapphire_koi", "Sapphire Koi", R.drawable.fish_rare_4, Rarity.LEGENDARY, 248, 2, 3),
        Fish("reef_shark", "Reef Shark", R.drawable.creature_1, Rarity.RARE, 125, 3, 3, true),
        Fish("barracuda", "Barracuda", R.drawable.creature_2, Rarity.UNCOMMON, 82, 2, 2, true),
        Fish("moray", "Moray Eel", R.drawable.creature_3, Rarity.UNCOMMON, 74, 2, 2, true),
        Fish("manta", "Manta Ray", R.drawable.creature_4, Rarity.RARE, 118, 3, 3, true),
        Fish("great_white", "Great White", R.drawable.shark, Rarity.LEGENDARY, 330, 4, 4, true),
        Fish("leviathan", "Abyss Leviathan", R.drawable.sea_monster, Rarity.LEGENDARY, 495, 4, 4, true),
    )

    val fishById = fish.associateBy { it.id }

    val zones = listOf(
        Zone(
            "calm_lake", "Calm Lake", "Still water and friendly fish.",
            R.drawable.bg_ocean, 0, 0, 1f, .05f,
            listOf("bluegill", "bass", "trout", "perch"),
        ),
        Zone(
            "lagoon", "Tropical Lagoon", "Warm shallows with colourful catches.",
            R.drawable.bg_reef, 500, 1, 1.35f, .09f,
            listOf("bluegill", "bass", "clownfish", "blue_tang", "butterfly", "pearl_koi"),
        ),
        Zone(
            "coral_reef", "Coral Reef", "Narrow coral lanes and sharp teeth.",
            R.drawable.bg_reef, 1500, 2, 1.7f, .13f,
            listOf("clownfish", "blue_tang", "butterfly", "snapper", "barracuda", "pearl_koi"),
        ),
        Zone(
            "open_ocean", "Open Ocean", "No shelter, bigger fish, real danger.",
            R.drawable.bg_ocean, 3200, 3, 2.1f, .17f,
            listOf("snapper", "barracuda", "moray", "reef_shark", "pearl_koi", "frost_koi"),
        ),
        Zone(
            "deep_ocean", "Deep Ocean", "Cold, dark and full of things that bite.",
            R.drawable.bg_ocean, 6000, 4, 2.6f, .21f,
            listOf("barracuda", "moray", "reef_shark", "manta", "frost_koi", "golden_koi", "great_white"),
        ),
        Zone(
            "ruins", "Underwater Ruins", "Drowned columns guard old artifacts.",
            R.drawable.bg_ruins, 10000, 5, 3.2f, .25f,
            listOf("moray", "manta", "pearl_koi", "frost_koi", "golden_koi", "sapphire_koi"),
        ),
        Zone(
            "kingdom", "Sunken Kingdom", "A drowned city where water glows gold.",
            R.drawable.bg_ruins, 16000, 6, 3.9f, .28f,
            listOf("manta", "reef_shark", "golden_koi", "sapphire_koi", "great_white", "leviathan"),
        ),
        Zone(
            "storm", "Storm Zone", "Lightning, whirlpools and the richest haul.",
            R.drawable.bg_storm, 24000, 7, 4.8f, .32f,
            listOf("reef_shark", "manta", "golden_koi", "sapphire_koi", "great_white", "leviathan"),
        ),
    )

    val gear = mapOf(
        GearSlot.ROD to listOf(
            Gear("Bamboo Rod", R.drawable.rod_1, 0, bonus = 1f),
            Gear("Carbon Rod", R.drawable.rod_2, 500, bonus = 1.25f),
            Gear("Deep Sea Rod", R.drawable.rod_3, 2200, 3, 1.5f),
            Gear("Golden Rod", R.drawable.rod_4, 7000, 8, 1.85f),
        ),
        GearSlot.NET to listOf(
            Gear("Hand Net", R.drawable.net_1, 0, bonus = 1f),
            Gear("Steel Net", R.drawable.net_2, 450, bonus = 1.25f),
            Gear("Wide Net", R.drawable.net_3, 1900, 3, 1.5f),
            Gear("Abyss Net", R.drawable.net_4, 6200, 7, 1.85f),
        ),
        GearSlot.FLOAT to listOf(
            Gear("Classic Float", R.drawable.float_1, 0, bonus = 0f),
            Gear("Sport Float", R.drawable.float_2, 420, bonus = .04f),
            Gear("Emerald Float", R.drawable.float_3, 1800, 2, .08f),
            Gear("Golden Float", R.drawable.float_4, 5600, 6, .14f),
        ),
        GearSlot.LURE to listOf(
            Gear("Red Worm", R.drawable.lure_1, 0, bonus = 1f),
            Gear("Gold Spinner", R.drawable.lure_2, 480, bonus = 1.15f),
            Gear("Minnow Plug", R.drawable.lure_3, 2000, 3, 1.35f),
            Gear("Squid Jig", R.drawable.lure_4, 6600, 7, 1.65f),
        ),
    )

    val objectives = listOf(
        "Catch 4 fish",
        "Sail past 300 m",
        "Bring home a treasure chest",
        "Collect 3 salvage pieces",
        "Land a rare fish",
    )

    // 7-day cycle; streak wraps back to day 1 after day 7.
    val dailyRewards = listOf(
        DailyReward(1, coins = 60),
        DailyReward(2, coins = 90),
        DailyReward(3, coins = 130, materials = 2),
        DailyReward(4, coins = 170, pearls = 1),
        DailyReward(5, coins = 230, materials = 3),
        DailyReward(6, coins = 300, pearls = 1, materials = 2),
        DailyReward(7, coins = 450, pearls = 2, materials = 4),
    )
}
