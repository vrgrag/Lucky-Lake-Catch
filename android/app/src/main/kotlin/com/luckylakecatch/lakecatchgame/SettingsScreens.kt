package com.luckylakecatch.lakecatchgame

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun SettingsScreen(
    store: GameStore,
    onBack: () -> Unit,
    onPrivacy: () -> Unit,
    onSupport: () -> Unit,
) {
    OceanBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            ScreenHeader("Settings", "Sound, graphics and help", onBack)
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionTitle("Game")
                SettingSwitch(Icons.Rounded.GraphicEq, "Sound effects", store.soundEnabled) {
                    store.updateSettings(sound = it)
                    if (it) SoundFx.click()
                }
                SettingSwitch(Icons.Rounded.MusicNote, "Ambient audio", store.musicEnabled) {
                    store.updateSettings(music = it)
                }
                SettingSwitch(Icons.Rounded.Vibration, "Haptic feedback", store.vibrationEnabled) {
                    store.updateSettings(vibration = it)
                    if (it) SoundFx.vibrate()
                }
                GamePanel(Modifier.fillMaxWidth()) {
                    Column {
                        Text("Graphics quality", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Higher quality adds more water effects. Gameplay is identical.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(top = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            listOf("Low", "Medium", "High").forEachIndexed { index, label ->
                                GameButton(
                                    label,
                                    Modifier.weight(1f),
                                    gold = store.graphicsQuality == index,
                                ) { store.updateSettings(graphics = index) }
                            }
                        }
                    }
                }
                SectionTitle("Legal & help")
                LinkPanel(Icons.Rounded.PrivacyTip, "Privacy Policy", "How the game handles data", onPrivacy)
                LinkPanel(Icons.Rounded.SupportAgent, "Support", "Help and contact information", onSupport)
                GamePanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, null, tint = OceanColors.Aqua)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Language", style = MaterialTheme.typography.titleMedium)
                            Text("English", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Text(
                    "Lucky Lake Catch • Version ${BuildConfig.VERSION_NAME}\n" +
                        "The game works offline. Internet is only used when opening legal or support pages.",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingSwitch(icon: ImageVector, title: String, value: Boolean, onChange: (Boolean) -> Unit) {
    GamePanel(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = OceanColors.Aqua)
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = value,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OceanColors.Gold,
                    checkedTrackColor = OceanColors.Surface,
                ),
            )
        }
    }
}

@Composable
private fun LinkPanel(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    GamePanel(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = OceanColors.Gold)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
            GameButton("OPEN", Modifier.width(88.dp), onClick = onClick)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPageScreen(title: String, url: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var failed by remember { mutableStateOf(!isOnline(context)) }
    OceanBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            ScreenHeader(title, "luckylakecatch.com", onBack)
            if (failed) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    AssetImage(R.drawable.lighthouse, Modifier.fillMaxWidth().weight(.5f))
                    Text("This page needs an internet connection.", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "The game itself remains fully playable offline. Connect to the internet and reopen this page.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.padding(8.dp))
                    GameButton("TRY AGAIN", Modifier.fillMaxWidth()) {
                        failed = !isOnline(context)
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        WebView(viewContext).apply {
                            setBackgroundColor(android.graphics.Color.WHITE)
                            settings.javaScriptEnabled = false
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView,
                                    request: WebResourceRequest,
                                ): Boolean {
                                    val host = request.url.host.orEmpty()
                                    return if (host == "luckylakecatch.com" || host.endsWith(".luckylakecatch.com")) {
                                        false
                                    } else {
                                        true
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView,
                                    request: WebResourceRequest,
                                    error: WebResourceError,
                                ) {
                                    if (request.isForMainFrame) failed = true
                                }
                            }
                            loadUrl(url)
                        }
                    },
                    update = { webView ->
                        if (webView.url != url) webView.loadUrl(url)
                    },
                )
            }
        }
    }
}

private fun isOnline(context: Context): Boolean {
    val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
    val network = manager.activeNetwork ?: return false
    val caps = manager.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
