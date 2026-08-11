package com.luckylakecatch.lakecatchgame

import android.content.pm.ActivityInfo
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var store: GameStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        store = GameStore(applicationContext)
        setContent {
            LuckyTheme {
                var loaded by remember { mutableStateOf(false) }
                if (!loaded) {
                    NativeLoadingScreen {
                        SoundFx.init(applicationContext, store)
                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        loaded = true
                    }
                } else {
                    LuckyLakeApp(store)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        SoundFx.enterBackground()
        store.save()
    }

    override fun onResume() {
        super.onResume()
        SoundFx.enterForeground()
    }
}

enum class GameScreen {
    MENU, MAP, PREP, EXPEDITION, RESULTS, BASE, BOAT, COLLECTION,
    TREASURES, INVENTORY, CRAFT, SHOP, SETTINGS, PRIVACY, SUPPORT,
}

@Composable
private fun LuckyLakeApp(store: GameStore) {
    var screen by remember { mutableStateOf(GameScreen.MENU) }
    var zone by remember {
        mutableStateOf(GameData.zones.firstOrNull { it.id == store.selectedZone } ?: GameData.zones.first())
    }
    var lastResult by remember { mutableStateOf<ExpeditionLoot?>(null) }

    fun go(next: GameScreen) {
        SoundFx.play(R.raw.menu_open, .7f)
        screen = next
    }

    BackHandler(enabled = screen != GameScreen.MENU) {
        screen = when (screen) {
            GameScreen.PREP -> GameScreen.MAP
            GameScreen.EXPEDITION -> GameScreen.MENU
            GameScreen.RESULTS -> GameScreen.MENU
            GameScreen.PRIVACY, GameScreen.SUPPORT -> GameScreen.SETTINGS
            else -> GameScreen.MENU
        }
    }

    when (screen) {
        GameScreen.MENU -> MainMenuScreen(store, onOpen = ::go)
        GameScreen.MAP -> MapScreen(
            store = store,
            onBack = { screen = GameScreen.MENU },
            onZone = {
                zone = it
                store.selectedZone = it.id
                store.save()
                screen = GameScreen.PREP
            },
        )
        GameScreen.PREP -> PrepScreen(
            store = store,
            zone = zone,
            onBack = { screen = GameScreen.MAP },
            onStart = {
                SoundFx.play(R.raw.expedition_start)
                screen = GameScreen.EXPEDITION
            },
        )
        GameScreen.EXPEDITION -> ExpeditionScreen(
            store = store,
            zone = zone,
            onExit = { result ->
                lastResult = result
                store.bank(result)
                screen = GameScreen.RESULTS
            },
        )
        GameScreen.RESULTS -> ResultsScreen(
            result = lastResult ?: ExpeditionLoot(0, 0, 0, 0, emptyMap(), 0, false, false),
            zone = zone,
            onHome = { screen = GameScreen.MENU },
            onAgain = { screen = GameScreen.PREP },
        )
        GameScreen.BASE -> BaseScreen(store) { screen = GameScreen.MENU }
        GameScreen.BOAT -> BoatScreen(store) { screen = GameScreen.MENU }
        GameScreen.COLLECTION -> CollectionScreen(store) { screen = GameScreen.MENU }
        GameScreen.TREASURES -> TreasuresScreen(store) { screen = GameScreen.MENU }
        GameScreen.INVENTORY -> InventoryScreen(store) { screen = GameScreen.MENU }
        GameScreen.CRAFT -> CraftScreen(store) { screen = GameScreen.MENU }
        GameScreen.SHOP -> ShopScreen(store) { screen = GameScreen.MENU }
        GameScreen.SETTINGS -> SettingsScreen(
            store = store,
            onBack = { screen = GameScreen.MENU },
            onPrivacy = { screen = GameScreen.PRIVACY },
            onSupport = { screen = GameScreen.SUPPORT },
        )
        GameScreen.PRIVACY -> WebPageScreen(
            title = "Privacy Policy",
            url = "https://luckylakecatch.com/privacy-policy.html",
            onBack = { screen = GameScreen.SETTINGS },
        )
        GameScreen.SUPPORT -> WebPageScreen(
            title = "Support",
            url = "https://luckylakecatch.com/support.html",
            onBack = { screen = GameScreen.SETTINGS },
        )
    }
}

@Composable
private fun NativeLoadingScreen(onComplete: () -> Unit) {
    val context = LocalContext.current
    val portrait = LocalConfiguration.current.screenHeightDp >= LocalConfiguration.current.screenWidthDp
    var realProgress by remember { mutableFloatStateOf(0f) }
    var shownProgress by remember { mutableFloatStateOf(0f) }
    var finished by remember { mutableStateOf(false) }
    val pulse by rememberInfiniteTransition(label = "loading").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Restart),
        label = "dots",
    )

    val resources = remember {
        listOf(
            R.drawable.logo, R.drawable.bg_ocean, R.drawable.bg_reef, R.drawable.bg_ruins,
            R.drawable.bg_storm, R.drawable.boat_small, R.drawable.boat_small_up,
            R.drawable.boat_upgraded, R.drawable.boat_upgraded_up, R.drawable.island_base,
            R.drawable.fisherman, R.drawable.chest, R.drawable.chest_sunken,
            R.drawable.fish_common_1, R.drawable.fish_common_2, R.drawable.fish_common_3,
            R.drawable.fish_common_4, R.drawable.fish_tropical_1, R.drawable.fish_tropical_2,
            R.drawable.fish_tropical_3, R.drawable.fish_tropical_4, R.drawable.fish_rare_1,
            R.drawable.fish_rare_2, R.drawable.fish_rare_3, R.drawable.fish_rare_4,
            R.drawable.shark, R.drawable.sea_monster, R.drawable.whirlpool,
            R.drawable.storm_cloud, R.drawable.artifact, R.drawable.pearl,
        )
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            resources.forEachIndexed { index, id ->
                BitmapFactory.decodeResource(context.resources, id)?.recycle()
                realProgress = (index + 1f) / resources.size
            }
        }
        finished = true
    }
    LaunchedEffect(realProgress, finished) {
        while (shownProgress < realProgress) {
            shownProgress = (shownProgress + .012f).coerceAtMost(realProgress)
            delay(16)
        }
        if (finished && shownProgress >= .999f) {
            delay(180)
            onComplete()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Image(
            painterResource(if (portrait) R.drawable.loading_portrait else R.drawable.loading_landscape),
            null,
            Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Transparent, Color(0xC0001526)),
                ),
            ),
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val dots = ".".repeat((pulse * 4).toInt().coerceIn(0, 3))
            Text(
                "Loading$dots  ${(shownProgress * 100).toInt()}%",
                style = MaterialTheme.typography.headlineMedium,
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xAA001A2C))
                    .padding(3.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(shownProgress)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF2CD3E8), Color(0xFF4CF0B5), Color(0xFFFFD24A)),
                            ),
                        )
                        .padding(vertical = 7.dp),
                )
            }
        }
    }
}
