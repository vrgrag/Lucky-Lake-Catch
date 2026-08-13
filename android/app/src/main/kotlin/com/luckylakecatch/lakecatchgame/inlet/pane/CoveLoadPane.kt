package com.luckylakecatch.lakecatchgame.inlet.pane

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.luckylakecatch.lakecatchgame.R

@Composable
fun CoveLoadPane(progress: Float) {
    val landscape = LocalConfiguration.current.orientation ==
        Configuration.ORIENTATION_LANDSCAPE
    BoxWithConstraints(Modifier.fillMaxSize().background(CovePalette.Abyss)) {
        val art = CovePaintedArt.cover(
            artWidth = if (landscape) CoveArtSize.BootLandW else CoveArtSize.BootPortW,
            artHeight = if (landscape) CoveArtSize.BootLandH else CoveArtSize.BootPortH,
            frameWidth = maxWidth,
            frameHeight = maxHeight,
        )
        Image(
            painter = painterResource(
                if (landscape) R.drawable.cove_boot_land else R.drawable.cove_boot_port,
            ),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
        )

        val barHeight = 16.dp
        val barTop = minDp(
            art.yOnScreen(if (landscape) 0.86f else 0.87f),
            maxHeight - barHeight - 28.dp,
        )
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = minDp(art.yOnScreen(if (landscape) 0.78f else 0.80f), barTop - 44.dp)),
        ) {
            CoveLoadingCaption()
        }

        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = barTop)
                .width(minDp(art.w(if (landscape) 0.55f else 0.72f), maxWidth * 0.78f))
                .height(barHeight)
                .clip(RoundedCornerShape(percent = 50))
                .background(Color(0x55000000)),
        ) {
            val animated by animateFloatAsState(
                targetValue = progress.coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 250),
                label = "loadingProgress",
            )
            Box(
                Modifier
                    .fillMaxWidth(fraction = animated)
                    .height(barHeight)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(goldBrush()),
            )
        }
    }
}
