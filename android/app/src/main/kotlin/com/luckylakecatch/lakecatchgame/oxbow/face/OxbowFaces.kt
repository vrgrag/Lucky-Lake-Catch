package com.luckylakecatch.lakecatchgame.oxbow.face

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import com.luckylakecatch.lakecatchgame.R

internal class OxbowLoadView(context: Context) : View(context) {
    var progress: Float = 0.05f
        set(value) {
            field = value.coerceIn(0f, 1f)
            postInvalidateOnAnimation()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var port: Bitmap? = null
    private var land: Bitmap? = null
    private var started = System.currentTimeMillis()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (port == null) port = BitmapFactory.decodeResource(resources, R.drawable.ox_boot_port)
        if (land == null) land = BitmapFactory.decodeResource(resources, R.drawable.ox_boot_land)
    }

    override fun onDraw(c: Canvas) {
        val bmp = if (width > height) land else port
        if (bmp != null) drawCropped(c, bmp)
        else c.drawColor(ABYSS)

        val barTop = height * 0.81f
        val barBot = height * 0.868f
        paint.color = Color.argb(200, 5, 28, 48)
        c.drawRoundRect(width * 0.12f, barTop, width * 0.88f, barBot, 20f, 20f, paint)
        paint.color = CYAN
        c.drawRoundRect(
            width * 0.13f,
            barTop + (barBot - barTop) * 0.2f,
            width * 0.13f + width * 0.74f * progress,
            barBot - (barBot - barTop) * 0.2f,
            16f,
            16f,
            paint,
        )
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = minOf(width, height) * 0.046f
        paint.typeface = Typeface.DEFAULT_BOLD
        val dots = ((System.currentTimeMillis() - started) / 420 % 3 + 1).toInt()
        c.drawText("Loading" + ".".repeat(dots), width / 2f, height * 0.785f, paint)
        if (progress < 1f) postInvalidateDelayed(140)
    }
}

internal class OxbowShoreView(
    context: Context,
    private val onRetry: () -> Unit,
) : View(context) {
    var busy: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var port: Bitmap? = null
    private var land: Bitmap? = null
    private var retryRect = RectF()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (port == null) port = BitmapFactory.decodeResource(resources, R.drawable.ox_dry_port)
        if (land == null) land = BitmapFactory.decodeResource(resources, R.drawable.ox_dry_land)
    }

    override fun onDraw(c: Canvas) {
        val bmp = if (width > height) land else port
        if (bmp != null) drawCropped(c, bmp)
        else c.drawColor(ABYSS)
        val wide = width > height
        val bw = if (wide) width * 0.34f else width * 0.6f
        val bh = if (wide) height * 0.145f else height * 0.07f
        val top = if (wide) height * 0.78f else height * 0.825f
        retryRect.set((width - bw) / 2f, top, (width + bw) / 2f, top + bh)
        drawPill(c, retryRect, if (busy) "..." else "Retry", filled = true)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP && retryRect.contains(event.x, event.y) && !busy) {
            onRetry()
            return true
        }
        return event.action == MotionEvent.ACTION_DOWN && retryRect.contains(event.x, event.y)
    }
}

internal class OxbowRippleView(
    context: Context,
    private val onAccept: () -> Unit,
    private val onSkip: () -> Unit,
) : View(context) {
    private var port: Bitmap? = null
    private var land: Bitmap? = null
    private var acceptRect = RectF()
    private var skipRect = RectF()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (port == null) port = BitmapFactory.decodeResource(resources, R.drawable.ox_ping_port)
        if (land == null) land = BitmapFactory.decodeResource(resources, R.drawable.ox_ping_land)
    }

    override fun onDraw(c: Canvas) {
        val bmp = if (width > height) land else port
        if (bmp != null) drawCropped(c, bmp)
        else c.drawColor(ABYSS)
        val wide = width > height
        val bw = if (wide) width * 0.28f else width * 0.56f
        val bh = if (wide) height * 0.082f else height * 0.058f
        val gap = if (wide) height * 0.016f else height * 0.014f
        // Landscape plaque ends ~0.70 of the art; keep Accept in the water strip below it.
        val acceptTop = if (wide) height * 0.775f else height * 0.80f
        acceptRect.set((width - bw) / 2f, acceptTop, (width + bw) / 2f, acceptTop + bh)
        skipRect.set((width - bw) / 2f, acceptRect.bottom + gap, (width + bw) / 2f, acceptRect.bottom + gap + bh)
        drawPill(c, acceptRect, "Accept", filled = true)
        drawPill(c, skipRect, "Skip", filled = false)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) {
            return acceptRect.contains(event.x, event.y) || skipRect.contains(event.x, event.y)
        }
        when {
            acceptRect.contains(event.x, event.y) -> onAccept()
            skipRect.contains(event.x, event.y) -> onSkip()
            else -> return false
        }
        return true
    }
}

private const val ABYSS = 0xFF05243D.toInt()
private const val CYAN = 0xFF20CFE5.toInt()
private const val GOLD = 0xFFE8C36A.toInt()

private fun View.drawCropped(c: Canvas, bmp: Bitmap) {
    val scale = maxOf(width / bmp.width.toFloat(), height / bmp.height.toFloat())
    val dw = bmp.width * scale
    val dh = bmp.height * scale
    c.drawBitmap(
        bmp,
        null,
        RectF((width - dw) / 2f, (height - dh) / 2f, (width + dw) / 2f, (height + dh) / 2f),
        null,
    )
}

private fun View.drawPill(c: Canvas, rect: RectF, label: String, filled: Boolean) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val radius = rect.height() / 2f
    if (filled) {
        paint.color = GOLD
        c.drawRoundRect(rect, radius, radius, paint)
        paint.color = ABYSS
    } else {
        paint.color = Color.argb(170, 5, 28, 48)
        c.drawRoundRect(rect, radius, radius, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.WHITE
        c.drawRoundRect(rect, radius, radius, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
    }
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = rect.height() * 0.4f
    paint.typeface = Typeface.DEFAULT_BOLD
    val y = rect.centerY() - (paint.descent() + paint.ascent()) / 2f
    c.drawText(label, rect.centerX(), y, paint)
}
