package com.luckylakecatch.lakecatchgame.inlet.pipe

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.luckylakecatch.lakecatchgame.inlet.kind.InletMode
import com.luckylakecatch.lakecatchgame.inlet.mark.InletMark

/**
 * Dual store: terse flags in a plain prefs file, URLs in an encrypted
 * one. If the keystore cannot open, URLs live in memory for this process.
 */
class InletVault(context: Context) {

    private val app = context.applicationContext

    private val plain: SharedPreferences =
        app.getSharedPreferences(PLAIN_FILE, Context.MODE_PRIVATE)

    private val sealed: SharedPreferences? = runCatching {
        val key = MasterKey.Builder(app)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            app,
            SECRET_FILE,
            key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }.getOrNull()

    private val scratch = HashMap<String, String?>()

    private fun readSealed(key: String): String? =
        sealed?.getString(key, null) ?: scratch[key]

    private fun writeSealed(key: String, value: String?) {
        val store = sealed
        if (store == null) {
            scratch[key] = value
            return
        }
        val editor = store.edit()
        if (value.isNullOrEmpty()) editor.remove(key) else editor.putString(key, value)
        editor.apply()
    }

    fun readMode(): InletMode = InletMode.fromWire(plain.getString(K_MODE, null))

    fun writeMode(mode: InletMode) {
        plain.edit().putString(K_MODE, mode.wire).apply()
    }

    fun readCachedLink(): String? = readSealed(K_CACHED_LINK)

    fun writeCachedLink(link: String) = writeSealed(K_CACHED_LINK, link)

    fun readLinkTtl(): Long? =
        if (plain.contains(K_LINK_TTL)) plain.getLong(K_LINK_TTL, 0L) else null

    fun writeLinkTtl(unixSeconds: Long) {
        plain.edit().putLong(K_LINK_TTL, unixSeconds).apply()
    }

    fun hasUsableLink(): Boolean {
        if (readCachedLink().isNullOrEmpty()) return false
        val ttl = readLinkTtl() ?: return true
        return ttl == 0L || nowSeconds() < ttl
    }

    fun stashPushLink(link: String?) = writeSealed(K_PUSH_LINK, link)

    fun takePushLink(): String? {
        val link = readSealed(K_PUSH_LINK) ?: return null
        writeSealed(K_PUSH_LINK, null)
        return link.ifEmpty { null }
    }

    fun readPushToken(): String? = readSealed(K_PUSH_TOKEN)

    fun writePushToken(token: String?) = writeSealed(K_PUSH_TOKEN, token)

    fun isPushAllowed(): Boolean = plain.getBoolean(K_PUSH_ALLOWED, false)

    fun markPushAllowed(value: Boolean) {
        plain.edit().putBoolean(K_PUSH_ALLOWED, value).apply()
    }

    fun isPushBlockedByOs(): Boolean = plain.getBoolean(K_PUSH_BLOCKED_OS, false)

    fun markPushBlockedByOs() {
        plain.edit().putBoolean(K_PUSH_BLOCKED_OS, true).apply()
    }

    fun wasOsAsked(): Boolean = plain.getBoolean(K_PUSH_OS_ASKED, false)

    fun markOsAsked() {
        plain.edit().putBoolean(K_PUSH_OS_ASKED, true).apply()
    }

    fun armInviteCooldown() {
        // Calendar days, not wall-clock seconds — testers who jump the
        // device date by N days must see the invite again on day N.
        plain.edit().putLong(K_INVITE_UNTIL_DAY, epochDay() + InletMark.INVITE_COOLDOWN_DAYS).apply()
    }

    fun shouldOfferInvite(host: Activity): Boolean {
        if (isPushAllowed() || isPushBlockedByOs()) return false
        if (osGranted()) {
            markPushAllowed(true)
            return false
        }
        if (osRefusedForGood(host)) {
            markPushBlockedByOs()
            return false
        }
        val untilDay = if (plain.contains(K_INVITE_UNTIL_DAY)) {
            plain.getLong(K_INVITE_UNTIL_DAY, 0L)
        } else {
            0L
        }
        return epochDay() >= untilDay
    }

    /**
     * True only on API 33+ with the runtime grant. Returning true on
     * older APIs would skip the invite screen entirely.
     */
    fun osGranted(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun osRefusedForGood(host: Activity): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            wasOsAsked() &&
                !host.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            !NotificationManagerCompat.from(host).areNotificationsEnabled()
        }

    private fun nowSeconds(): Long = System.currentTimeMillis() / 1000L

    private fun epochDay(): Long = nowSeconds() / 86_400L

    private companion object {
        const val PLAIN_FILE = "jetty_plain_v1"
        const val SECRET_FILE = "jetty_seal_v1"
        const val K_MODE = "dock_lane"
        const val K_CACHED_LINK = "dock_blob"
        const val K_LINK_TTL = "dock_ttl"
        const val K_PUSH_LINK = "dock_held"
        const val K_PUSH_TOKEN = "dock_ping"
        const val K_INVITE_UNTIL_DAY = "dock_nudge_day"
        const val K_PUSH_ALLOWED = "dock_ok"
        const val K_PUSH_BLOCKED_OS = "dock_blocked"
        const val K_PUSH_OS_ASKED = "dock_asked"
    }
}
