package com.luckylakecatch.lakecatchgame.inlet.pane

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.luckylakecatch.lakecatchgame.R

/**
 * No-connection screen. Artwork covers the screen edge to edge; the button
 * tracks the plaque painted into it.
 */
@Composable
fun CoveOfflinePane(
    busy: Boolean = false,
    onRetry: () -> Unit,
) {
    val landscape = LocalConfiguration.current.orientation ==
        Configuration.ORIENTATION_LANDSCAPE
    CoveFullBleedBackdrop(
        artRes = if (landscape) R.drawable.cove_dry_land else R.drawable.cove_dry_port,
        artWidth = if (landscape) CoveArtSize.PromoLandW else CoveArtSize.PromoPortW,
        artHeight = if (landscape) CoveArtSize.PromoLandH else CoveArtSize.PromoPortH,
    ) { art ->
        val band = if (landscape) CovePlaqueBand.OfflineLandscape else CovePlaqueBand.OfflinePortrait
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = art.onPlaque(band.first, maxHeight, 54.dp))
                .width(minDp(art.w(0.55f), maxWidth * 0.6f))
                .height(54.dp),
        ) {
            CovePillButton(
                label = "Retry",
                busy = busy,
                brush = goldBrush(),
                onTap = onRetry,
            )
        }
    }
}

/**
 * Push opt-in. Portrait: stacked Accept + Skip. Landscape: side by side.
 */
@Composable
fun CoveInvitePane(
    onAccept: () -> Unit,
    onSkip: () -> Unit,
) {
    val landscape = LocalConfiguration.current.orientation ==
        Configuration.ORIENTATION_LANDSCAPE
    CoveFullBleedBackdrop(
        artRes = if (landscape) R.drawable.cove_ping_land else R.drawable.cove_ping_port,
        artWidth = if (landscape) CoveArtSize.PromoLandW else CoveArtSize.PromoPortW,
        artHeight = if (landscape) CoveArtSize.PromoLandH else CoveArtSize.PromoPortH,
    ) { art ->
        val band = if (landscape) CovePlaqueBand.InviteLandscape else CovePlaqueBand.InvitePortrait
        if (landscape) {
            val pill = minDp(art.w(0.26f), maxWidth * 0.3f)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = art.onPlaque(band.first, maxHeight, 52.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(Modifier.width(pill).height(52.dp)) {
                    CovePillButton(label = "Accept", brush = goldBrush(), onTap = onAccept)
                }
                Box(Modifier.width(pill).height(52.dp)) {
                    CovePillButton(label = "Skip", brush = mutedTealBrush(), onTap = onSkip)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = art.onPlaque(band.first, maxHeight, 118.dp))
                    .width(minDp(art.w(0.70f), maxWidth * 0.74f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.fillMaxWidth().height(56.dp)) {
                    CovePillButton(label = "Accept", brush = goldBrush(), onTap = onAccept)
                }
                Box(Modifier.fillMaxWidth().height(50.dp)) {
                    CovePillButton(label = "Skip", brush = mutedTealBrush(), onTap = onSkip)
                }
            }
        }
    }
}

@Composable
private fun CoveFullBleedBackdrop(
    artRes: Int,
    artWidth: Int,
    artHeight: Int,
    content: @Composable BoxWithConstraintsScope.(CovePaintedArt) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(CovePalette.Abyss)) {
        val art = CovePaintedArt.cover(artWidth, artHeight, maxWidth, maxHeight)
        Image(
            painter = painterResource(artRes),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
        )
        content(art)
    }
}

internal fun minDp(a: Dp, b: Dp): Dp = if (a.value <= b.value) a else b

@Composable
internal fun CovePillButton(
    label: String,
    brush: Brush,
    onTap: () -> Unit,
    busy: Boolean = false,
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(90),
        label = "pillScale",
    )
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .fillMaxSize()
            .scale(scale)
            .shadow(6.dp, shape, ambientColor = Color(0x66000000), spotColor = Color(0x99000000))
            .clip(shape)
            .background(brush)
            .pointerInput(busy) {
                if (busy) return@pointerInput
                detectTapGestures(
                    onPress = {
                        pressed = true
                        val released = tryAwaitRelease()
                        pressed = false
                        if (released) onTap()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.White,
                strokeWidth = 2.5.dp,
            )
        } else {
            Text(label, style = CoveButtonTextStyle)
        }
    }
}
