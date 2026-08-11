package com.luckylakecatch.lakecatchgame

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object OceanColors {
    val Abyss = Color(0xFF05243D)
    val Deep = Color(0xFF0A3C63)
    val Ocean = Color(0xFF0E6BA8)
    val Surface = Color(0xFF17A0D6)
    val Aqua = Color(0xFF3FD0E0)
    val Foam = Color(0xFFE8FBFF)
    val Gold = Color(0xFFFFC53D)
    val Coral = Color(0xFFFF7A59)
    val Danger = Color(0xFFE84C3D)
    val Leaf = Color(0xFF4CD07D)
}

@Composable
fun LuckyTheme(content: @Composable () -> Unit) {
    val body = FontFamily(Font(R.font.nunito_regular))
    val display = FontFamily(Font(R.font.luckiest_guy))
    MaterialTheme(
        colorScheme = androidx.compose.material3.darkColorScheme(
            primary = OceanColors.Aqua,
            secondary = OceanColors.Gold,
            background = OceanColors.Abyss,
            surface = OceanColors.Deep,
            onBackground = OceanColors.Foam,
            onSurface = OceanColors.Foam,
        ),
        typography = androidx.compose.material3.Typography(
            displayLarge = TextStyle(
                fontFamily = display, fontWeight = FontWeight.Normal,
                fontSize = 34.sp, color = OceanColors.Foam,
            ),
            headlineLarge = TextStyle(
                fontFamily = display, fontWeight = FontWeight.Normal,
                fontSize = 28.sp, color = OceanColors.Foam,
            ),
            headlineMedium = TextStyle(
                fontFamily = display, fontWeight = FontWeight.Normal,
                fontSize = 22.sp, color = OceanColors.Foam,
            ),
            titleLarge = TextStyle(
                fontFamily = body, fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp, color = OceanColors.Foam,
            ),
            titleMedium = TextStyle(
                fontFamily = body, fontWeight = FontWeight.Bold,
                fontSize = 15.sp, color = OceanColors.Foam,
            ),
            bodyLarge = TextStyle(
                fontFamily = body, fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp, color = OceanColors.Foam,
            ),
            bodyMedium = TextStyle(
                fontFamily = body, fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp, color = Color(0xFFCDE9F7),
            ),
            labelLarge = TextStyle(
                fontFamily = body, fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp, color = OceanColors.Foam,
            ),
            labelMedium = TextStyle(
                fontFamily = body, fontWeight = FontWeight.Bold,
                fontSize = 12.sp, color = Color(0xFF9FC7DE),
            ),
        ),
        content = content,
    )
}

@Composable
fun OceanBackground(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF0B4C7A), OceanColors.Abyss)),
            ),
    ) { content() }
}

@Composable
fun GamePanel(
    modifier: Modifier = Modifier,
    accent: Color = Color.White.copy(alpha = .2f),
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xE60E5A8C), Color(0xE6072D4C))),
            )
            .border(1.dp, accent, RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) { content() }
}

@Composable
fun AssetImage(
    @DrawableRes image: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    Image(
        painter = painterResource(image),
        contentDescription = null,
        modifier = modifier,
        contentScale = contentScale,
    )
}

@Composable
fun GameButton(
    label: String,
    modifier: Modifier = Modifier,
    gold: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = when {
        danger -> listOf(Color(0xFFFF8A6B), Color(0xFFCF3524))
        gold -> listOf(Color(0xFFFFE07A), Color(0xFFE79B12))
        else -> listOf(Color(0xFF52E3F0), Color(0xFF139CC9))
    }
    Box(
        modifier
            .height(54.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(Brush.verticalGradient(colors))
            .border(1.dp, Color.White.copy(.35f), RoundedCornerShape(17.dp))
            .clickable(enabled = enabled) { SoundFx.click(); onClick() }
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 17.sp,
                color = if (gold) Color(0xFF4A2C00) else OceanColors.Foam,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun ScreenHeader(title: String, subtitle: String = "", onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            color = Color.White.copy(.12f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(42.dp).clickable { SoundFx.close(); onBack() },
        ) {
            Icon(Icons.Rounded.ArrowBack, null, tint = OceanColors.Foam, modifier = Modifier.padding(9.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.headlineMedium, maxLines = 1)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

@Composable
fun ResourceStrip(store: GameStore, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ResourceChip(R.drawable.coin_3, store.coins, OceanColors.Gold)
        ResourceChip(R.drawable.pearl, store.pearls, Color(0xFFEFE6FF))
        ResourceChip(R.drawable.artifact, store.artifacts, OceanColors.Aqua)
        ResourceChip(R.drawable.rock_4, store.materials, OceanColors.Leaf)
    }
}

@Composable
private fun RowScope.ResourceChip(@DrawableRes image: Int, value: Int, color: Color) {
    Row(
        Modifier
            .weight(1f)
            .height(34.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0x55021F33))
            .border(1.dp, color.copy(.35f), RoundedCornerShape(11.dp))
            .padding(horizontal = 5.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AssetImage(image, Modifier.size(21.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            if (value < 10_000) "$value" else "${value / 1000}k",
            style = MaterialTheme.typography.labelLarge.copy(color = color),
            maxLines = 1,
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelLarge.copy(color = OceanColors.Aqua, letterSpacing = 1.2.sp),
        modifier = modifier.padding(top = 6.dp, bottom = 8.dp),
    )
}

@Composable
fun CostLine(coins: Int = 0, pearls: Int = 0, materials: Int = 0) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (coins > 0) {
            AssetImage(R.drawable.coin_3, Modifier.size(20.dp))
            Text("$coins", style = MaterialTheme.typography.labelLarge)
        }
        if (pearls > 0) {
            Spacer(Modifier.width(8.dp))
            AssetImage(R.drawable.pearl, Modifier.size(20.dp))
            Text("$pearls", style = MaterialTheme.typography.labelLarge)
        }
        if (materials > 0) {
            Spacer(Modifier.width(8.dp))
            AssetImage(R.drawable.rock_4, Modifier.size(20.dp))
            Text("$materials", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun EmptyState(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(24.dp),
    )
}

object SoundFx {
    private var pool: SoundPool? = null
    private var vibrator: Vibrator? = null
    private val ids = mutableMapOf<Int, Int>()
    private var store: GameStore? = null

    /** Game loops read this to freeze while the app sits in the background. */
    var foreground by mutableStateOf(true)
        private set

    fun init(context: Context, gameStore: GameStore) {
        if (pool != null) return
        store = gameStore
        pool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        vibrator = context.getSystemService(Vibrator::class.java)
        listOf(
            R.raw.button_click, R.raw.menu_open, R.raw.menu_close, R.raw.expedition_start,
            R.raw.fishing_cast, R.raw.fish_bite, R.raw.fish_catch, R.raw.rare_catch,
            R.raw.resource_collection, R.raw.storm_warning, R.raw.treasure_chest_open,
            R.raw.upgrade_complete, R.raw.boat_repair, R.raw.boat_movement,
        ).forEach { ids[it] = pool!!.load(context, it, 1) }
    }

    fun play(@RawRes raw: Int, volume: Float = 1f) {
        if (!foreground || store?.soundEnabled != true) return
        ids[raw]?.let { pool?.play(it, volume, volume, 1, 0, 1f) }
    }

    fun enterBackground() {
        foreground = false
        pool?.autoPause()
    }

    fun enterForeground() {
        foreground = true
        pool?.autoResume()
    }

    fun click() = play(R.raw.button_click, .65f)
    fun close() = play(R.raw.menu_close, .65f)

    fun vibrate(strong: Boolean = false) {
        if (store?.vibrationEnabled != true) return
        val device = vibrator ?: return
        if (!device.hasVibrator()) return
        // Some OEM builds still reject the call; haptics must never crash the run.
        runCatching {
            device.vibrate(
                VibrationEffect.createOneShot(if (strong) 55L else 20L, if (strong) 180 else 90),
            )
        }
    }
}
