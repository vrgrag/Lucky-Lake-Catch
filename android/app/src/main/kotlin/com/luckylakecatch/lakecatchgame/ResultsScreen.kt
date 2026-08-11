package com.luckylakecatch.lakecatchgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ResultsScreen(
    result: ExpeditionLoot,
    zone: Zone,
    onHome: () -> Unit,
    onAgain: () -> Unit,
) {
    OceanBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (result.emergency) "EMERGENCY RETURN" else "EXPEDITION COMPLETE",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        color = if (result.emergency) OceanColors.Danger else OceanColors.Gold,
                        fontSize = 25.sp,
                    ),
                    textAlign = TextAlign.Center,
                )
                Text(
                    if (result.emergency) "The tow home saved half of your current haul."
                    else "Everything aboard is now safely stored at the base.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                AssetImage(
                    if (result.emergency) R.drawable.lighthouse else R.drawable.island_base,
                    Modifier.height(130.dp),
                )
                GamePanel(Modifier.fillMaxWidth()) {
                    Column {
                        SummaryLine("Zone", zone.name)
                        SummaryLine("Distance sailed", "${result.distance} m")
                        SummaryLine(
                            "Objective",
                            if (result.objectiveDone) "Complete +${(140 * zone.multiplier).toInt()}" else "Not complete",
                            if (result.objectiveDone) OceanColors.Leaf else null,
                        )
                    }
                }
                SectionTitle("Hauled home", Modifier.fillMaxWidth())
                GamePanel(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        LootItem(R.drawable.coin_3, result.coins, "Coins")
                        LootItem(R.drawable.pearl, result.pearls, "Pearls")
                        LootItem(R.drawable.rock_4, result.materials, "Salvage")
                        LootItem(R.drawable.artifact, result.artifacts, "Artifacts")
                    }
                }
                SectionTitle("Catch log", Modifier.fillMaxWidth())
                GamePanel(Modifier.fillMaxWidth()) {
                    if (result.fish.isEmpty()) {
                        EmptyState("No fish made it into the hold this time.")
                    } else {
                        Column {
                            result.fish.forEach { (id, count) ->
                                val fish = GameData.fishById[id] ?: return@forEach
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AssetImage(fish.image, Modifier.size(62.dp, 42.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(fish.name, style = MaterialTheme.typography.titleMedium)
                                        Text(fish.rarity.label, color = fish.rarity.color)
                                    }
                                    Text("x$count", color = OceanColors.Gold)
                                }
                            }
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GameButton("BASE", Modifier.weight(1f), onClick = onHome)
                GameButton("SAIL AGAIN", Modifier.weight(1f), gold = true, onClick = onAgain)
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, color: androidx.compose.ui.graphics.Color? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(color = color ?: OceanColors.Foam))
    }
}

@Composable
private fun LootItem(image: Int, value: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AssetImage(image, Modifier.size(42.dp))
        Text("+$value", style = MaterialTheme.typography.labelLarge.copy(color = OceanColors.Gold))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
