package com.luckylakecatch.lakecatchgame.inlet.pane

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object CovePalette {
    val Abyss = Color(0xFF05243D)
    val Deep = Color(0xFF0A3C63)
    val GoldStart = Color(0xFFFFE082)
    val GoldEnd = Color(0xFFE0891A)
    val TealStart = Color(0xFF3FD0E0)
    val TealEnd = Color(0xFF0E6BA8)
    val TealDeep = Color(0xFF083F66)
    val Foam = Color(0xFFE8FBFF)
}

@Composable
fun CoveShellTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        background = CovePalette.Abyss,
        surface = CovePalette.Deep,
        primary = CovePalette.GoldStart,
        onPrimary = Color.White,
        onBackground = CovePalette.Foam,
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalTextStyle provides TextStyle(
                color = CovePalette.Foam,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            ),
        ) { content() }
    }
}

fun goldBrush(): Brush = Brush.verticalGradient(
    colors = listOf(CovePalette.GoldStart, CovePalette.GoldEnd),
)

fun mutedTealBrush(): Brush = Brush.verticalGradient(
    colors = listOf(CovePalette.TealEnd, CovePalette.TealDeep),
)

val CoveButtonTextStyle: TextStyle = TextStyle(
    color = Color.White,
    fontSize = 18.sp,
    fontWeight = FontWeight.Bold,
    lineHeight = 18.sp,
    letterSpacing = 0.4.sp,
    shadow = Shadow(
        color = Color(0x99001730),
        offset = Offset(0f, 2f),
        blurRadius = 4f,
    ),
)

@Composable
fun CoveSpinnerOverlay(size: Dp = 32.dp) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size + 24.dp)
                .background(Color(0x66000000), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(size),
                color = Color.White,
                strokeWidth = 3.dp,
            )
        }
    }
}

@Composable
fun CoveLoadingCaption() {
    val phase by rememberDotsPhase()
    val dots = when (phase) {
        0 -> ""
        1 -> "."
        2 -> ". ."
        else -> ". . ."
    }
    Text(
        text = "Loading $dots",
        style = TextStyle(
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.5.sp,
            shadow = Shadow(
                color = Color(0xB3000000),
                offset = Offset(0f, 2f),
                blurRadius = 6f,
            ),
        ),
    )
}
