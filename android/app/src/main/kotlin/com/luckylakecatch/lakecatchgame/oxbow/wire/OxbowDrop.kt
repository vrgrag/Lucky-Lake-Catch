package com.luckylakecatch.lakecatchgame.oxbow.wire

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.luckylakecatch.lakecatchgame.BuildConfig
import com.luckylakecatch.lakecatchgame.R
import com.luckylakecatch.lakecatchgame.oxbow.OxbowApp
import com.luckylakecatch.lakecatchgame.oxbow.OxbowBootActivity
import com.luckylakecatch.lakecatchgame.oxbow.core.OxbowLane
import com.luckylakecatch.lakecatchgame.oxbow.lock.OxbowHref
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

internal object OxbowDrop {

    const val CHANNEL_ID = "oxbow_lake_chime"
    private const val CHANNEL_NAME = "Lake alerts"
    private const val CHANNEL_DESC = "Catch bonuses and lake updates"
    private const val TAG = "OxbowDrop"

    const val EXTRA_URL = "ox_href"
    const val EXTRA_FROM_PUSH = "ox_from_bell"

    private val RAW_URL_KEYS = listOf("url", "link", "target_url")

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (mgr.getNotificationChannel(CHANNEL_ID) != null) return
        mgr.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
                description = CHANNEL_DESC
                enableLights(true)
                enableVibration(true)
            },
        )
    }

    suspend fun fetchToken(): String? = suspendCancellableCoroutine { cont ->
        runCatching {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }

    fun extractUrl(intent: Intent?): String? {
        if (intent == null) return null
        val own = intent.getStringExtra(EXTRA_URL)
        val raw = RAW_URL_KEYS.firstNotNullOfOrNull { intent.getStringExtra(it) }
        return OxbowHref.pick(own ?: raw)
    }

    internal fun buildTapIntent(ctx: Context, url: String?): Intent =
        Intent(ctx, OxbowBootActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_FROM_PUSH, true)
            if (!url.isNullOrEmpty()) putExtra(EXTRA_URL, url)
        }

    internal fun render(ctx: Context, title: String, body: String, url: String?, imageUrl: String?) {
        ensureChannel(ctx)
        val pending = PendingIntent.getActivity(
            ctx,
            System.currentTimeMillis().toInt(),
            buildTapIntent(ctx, url),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_ox_flame)
            .setColor(ContextCompat.getColor(ctx, R.color.ox_hook))
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        val bitmap = imageUrl?.takeIf { it.isNotEmpty() }?.let(::loadBitmap)
        if (bitmap != null) {
            builder
                .setLargeIcon(bitmap)
                .setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(bitmap)
                        .bigLargeIcon(null as Bitmap?),
                )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        val id = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
        val mgr = NotificationManagerCompat.from(ctx)
        if (!mgr.areNotificationsEnabled()) return
        runCatching { mgr.notify(id, builder.build()) }
            .onFailure {
                if (BuildConfig.DEBUG) Log.w(TAG, "notify failed: ${it.message}")
            }
    }

    suspend fun relayFreshToken(ctx: Context, token: String) {
        if (token.isEmpty()) return
        val app = ctx.applicationContext as? OxbowApp ?: return
        val tracker = runCatching { app.tracker }.getOrNull() ?: return
        val vault = OxbowKeep(ctx)
        val body = tracker.collectBody(firstLaunch = false)
        val ask = OxbowPost()
        ask.decorate(body, ctx, tracker, forcedToken = token)
        val reply = ask.query(body)
        if (vault.readLane() == OxbowLane.Web && reply.allowed && reply.hasLink) {
            reply.link?.let(vault::writeCachedLink)
            reply.ttl?.let(vault::writeLinkTtl)
        }
    }

    private fun loadBitmap(url: String): Bitmap? = runCatching {
        OxbowChrome.http.newCall(okhttp3.Request.Builder().url(url).get().build())
            .execute().use { resp ->
                val body = resp.body
                if (!resp.isSuccessful || body == null) null
                else body.byteStream().use { BitmapFactory.decodeStream(it) }
            }
    }.getOrNull()
}

internal object OxbowPass {
    private val sink = AtomicReference<((String) -> Unit)?>(null)
    @Volatile var shellAlive: Boolean = false
    private val parked = AtomicReference<String?>(null)

    fun attach(sinkFn: (String) -> Unit) { sink.set(sinkFn) }
    fun detach() { sink.set(null) }

    fun offer(url: String): Boolean {
        sink.get()?.let { deliver ->
            deliver(url)
            return true
        }
        if (!shellAlive) return false
        parked.set(url)
        return true
    }

    fun drain(): String? = parked.getAndSet(null)
}

class OxbowDropService : FirebaseMessagingService() {

    private val bg = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onDestroy() {
        bg.cancel()
        super.onDestroy()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val vault = OxbowKeep(applicationContext)
        vault.writePushToken(token)
        bg.launch { OxbowDrop.relayFreshToken(applicationContext, token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val notification = message.notification
        val title = data["title"] ?: notification?.title.orEmpty()
        val body = data["body"] ?: notification?.body.orEmpty()
        if (title.isEmpty() && body.isEmpty()) return

        val url = OxbowHref.pick(data["url"] ?: data["link"] ?: data["target_url"])
        val image = data["image"] ?: notification?.imageUrl?.toString()
        val vault = OxbowKeep(applicationContext)
        val lane = vault.readLane()

        if (url != null && lane != OxbowLane.Native) {
            if (OxbowPass.offer(url)) {
                bg.launch { OxbowDrop.render(applicationContext, title, body, null, image) }
                return
            }
            vault.stashPushLink(url)
        }
        val tapUrl = if (lane == OxbowLane.Native) null else url
        bg.launch { OxbowDrop.render(applicationContext, title, body, tapUrl, image) }
    }
}
