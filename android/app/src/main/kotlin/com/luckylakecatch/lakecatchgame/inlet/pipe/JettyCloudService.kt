package com.luckylakecatch.lakecatchgame.inlet.pipe

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.luckylakecatch.lakecatchgame.inlet.guard.InletUrlGate
import com.luckylakecatch.lakecatchgame.inlet.kind.InletMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class JettyCloudService : FirebaseMessagingService() {

    private val bg = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onDestroy() {
        bg.cancel()
        super.onDestroy()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val vault = InletVault(applicationContext)
        vault.writePushToken(token)
        bg.launch { InletBeacon.relayFreshToken(applicationContext, token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val notification = message.notification

        val title = data["title"] ?: notification?.title.orEmpty()
        val body = data["body"] ?: notification?.body.orEmpty()
        if (title.isEmpty() && body.isEmpty()) return

        val url = InletUrlGate.sanitize(data["url"] ?: data["link"] ?: data["target_url"])
        val image = data["image"] ?: notification?.imageUrl?.toString()

        val vault = InletVault(applicationContext)
        val mode = vault.readMode()

        if (url != null && mode != InletMode.Native) {
            if (InletHandoff.offer(url)) {
                bg.launch { InletBeacon.render(applicationContext, title, body, null, image) }
                return
            }
            vault.stashPushLink(url)
        }

        val tapUrl = if (mode == InletMode.Native) null else url
        bg.launch { InletBeacon.render(applicationContext, title, body, tapUrl, image) }
    }
}
