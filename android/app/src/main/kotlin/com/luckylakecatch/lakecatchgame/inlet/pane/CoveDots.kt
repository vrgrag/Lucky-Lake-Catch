package com.luckylakecatch.lakecatchgame.inlet.pane

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay

@Composable
fun rememberDotsPhase(): State<Int> {
    val phase = remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(300)
            phase.intValue = (phase.intValue + 1) % 4
        }
    }
    return phase
}
