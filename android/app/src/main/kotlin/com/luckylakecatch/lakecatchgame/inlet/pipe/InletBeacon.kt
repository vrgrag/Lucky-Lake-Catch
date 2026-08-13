package com.luckylakecatch.lakecatchgame.inlet.pipe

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
import com.luckylakecatch.lakecatchgame.BuildConfig
import com.luckylakecatch.lakecatchgame.R
import com.luckylakecatch.lakecatchgame.inlet.InletBoot
import com.luckylakecatch.lakecatchgame.inlet.InletPortalActivity
import com.luckylakecatch.lakecatchgame.inlet.guard.InletUrlGate
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Push plumbing. [CHANNEL_ID] must match the manifest meta-data.
 */
object InletBeacon {

    // [FINGERPRINT]
    const val CHANNEL_ID = "reed_harbor_pings"
    private const val CHANNEL_NAME = "Lake alerts"
    private const val CHANNEL_DESC = "Catches, bonuses and important updates"
    private const val TAG = "InletBeacon"

    const val EXTRA_URL = "harbor_url"
    const val EXTRA_FROM_PUSH = "harbor_from_push"

    private val RAW_URL_KEYS = listOf("url", "link", "target_url")

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (mgr.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = CHANNEL_DESC
            enableLights(true)
            enableVibration(true)
        }
        mgr.createNotificationChannel(channel)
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
        return InletUrlGate.sanitize(own ?: raw)
    }

    fun isPushTap(intent: Intent?): Boolean {
        if (intent == null) return false
        if (intent.getBooleanExtra(EXTRA_FROM_PUSH, false)) return true
        return RAW_URL_KEYS.any { intent.hasExtra(it) }
    }

    internal fun buildTapIntent(ctx: Context, url: String?): Intent =
        Intent(ctx, InletPortalActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_FROM_PUSH, true)
            if (!url.isNullOrEmpty()) putExtra(EXTRA_URL, url)
        }

    internal fun render(ctx: Context, title: String, body: String, url: String?, imageUrl: String?) {
        ensureChannel(ctx)
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return

        val pending = PendingIntent.getActivity(
            ctx,
            System.currentTimeMillis().toInt(),
            buildTapIntent(ctx, url),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_cove_flame)
            .setColor(ContextCompat.getColor(ctx, R.color.cove_flame))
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
        runCatching { NotificationManagerCompat.from(ctx).notify(id, builder.build()) }
    }

    suspend fun relayFreshToken(ctx: Context, token: String) {
        if (token.isEmpty()) return
        val app = ctx.applicationContext as? InletBoot ?: return
        val tracker = runCatching { app.tracker }.getOrNull() ?: return
        val body = tracker.collectBody(firstLaunch = false)
        val ask = InletAsk()
        ask.decorate(body, ctx, tracker, forcedToken = token)
        ask.query(body)
    }

    private fun loadBitmap(url: String): Bitmap? = runCatching {
        InletAgent.http.newCall(okhttp3.Request.Builder().url(url).get().build())
            .execute().use { resp ->
                val payload = resp.body
                if (!resp.isSuccessful || payload == null) null
                else payload.byteStream().use { BitmapFactory.decodeStream(it) }
            }
    }.getOrElse {
        if (BuildConfig.DEBUG) Log.w(TAG, "big-picture load failed: ${it.message}")
        null
    }
}
