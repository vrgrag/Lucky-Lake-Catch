package com.luckylakecatch.lakecatchgame.inlet.pane

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * Replays [androidx.compose.ui.layout.ContentScale.Crop]: the artwork is blown
 * up until it covers the whole screen, so no letterbox bars are ever painted.
 * The rect it describes may stick out past the screen edges — [left] and [top]
 * go negative then — which is exactly what lets buttons follow the painted
 * plaque instead of drifting with the window.
 */
internal data class CovePaintedArt(
    val left: Dp,
    val top: Dp,
    val width: Dp,
    val height: Dp,
) {
    /** Y of an artwork fraction measured from the top of the screen. */
    fun yOnScreen(frac: Float): Dp = (top + height * frac).coerceAtLeast(0.dp)

    fun w(frac: Float): Dp = width * frac

    /**
     * Just under the caption baked into the plaque at [start]. On screens far
     * wider than the artwork the crop pushes the plaque past the bottom edge,
     * so the result is capped to keep [needs] worth of controls visible.
     */
    fun onPlaque(start: Float, frameHeight: Dp, needs: Dp, gap: Dp = 8.dp): Dp {
        val wanted = yOnScreen(start) + gap
        val limit = (frameHeight - needs - 16.dp).coerceAtLeast(0.dp)
        return if (wanted > limit) limit else wanted
    }

    companion object {
        fun cover(artWidth: Int, artHeight: Int, frameWidth: Dp, frameHeight: Dp): CovePaintedArt {
            val factor = max(frameWidth.value / artWidth, frameHeight.value / artHeight)
            val paintedW = artWidth * factor
            val paintedH = artHeight * factor
            return CovePaintedArt(
                left = ((frameWidth.value - paintedW) / 2f).dp,
                top = ((frameHeight.value - paintedH) / 2f).dp,
                width = paintedW.dp,
                height = paintedH.dp,
            )
        }
    }
}

internal object CoveArtSize {
    const val PromoPortW = 460
    const val PromoPortH = 1024
    const val PromoLandW = 1024
    const val PromoLandH = 460
    const val BootPortW = 1080
    const val BootPortH = 2400
    const val BootLandW = 2400
    const val BootLandH = 1080
}

/**
 * Empty strip on the wooden plaque, as fractions of the source bitmap.
 * Buttons sit just under the baked caption, inside [start, end].
 */
internal object CovePlaqueBand {
    val InvitePortrait = 0.608f to 0.638f
    val InviteLandscape = 0.688f to 0.745f
    val OfflinePortrait = 0.615f to 0.642f
    val OfflineLandscape = 0.685f to 0.745f
}
