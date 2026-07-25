package com.manral.scratchcard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min

class ScratchView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var scratchThreshold: Float = 0.5f
    var strokeWidthPx: Float = 90f
    var cornerRadiusPx: Float = 48f
    var onRevealListener: (() -> Unit)? = null

    private var foilBitmap: Bitmap? = null
    private var foilCanvas: Canvas? = null

    private val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val gradientPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clipPath = Path()
    private val scratchPath = Path()
    private var lastX = 0f
    private var lastY = 0f
    private var isRevealed = false
    private var erasedBounds = RectF()
    private var hasErased = false

    var onDrawFoilContent: ((Canvas, Int, Int) -> Unit)? = null

    var foilIconRes: Int = 0

    private val confettiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3D6FE0")
        style = Paint.Style.FILL
    }

    private fun drawDefaultFoilContent(canvas: Canvas, w: Int, h: Int) {
        val rnd = java.util.Random(42)
        repeat(18) {
            val x = rnd.nextInt(w).toFloat()
            val y = rnd.nextInt(h).toFloat()
            val size = 6f + rnd.nextInt(10)
            if (rnd.nextBoolean()) {
                canvas.drawRect(x, y, x + size, y + size * 1.6f, confettiPaint)
            } else {
                canvas.drawCircle(x, y, size / 2.5f, confettiPaint)
            }
        }

        val iconRes = foilIconRes
        if (iconRes != 0) {
            val drawable = androidx.core.content.ContextCompat.getDrawable(context, iconRes)
            if (drawable != null) {
                val iconSize = (min(w, h) * 0.44f).toInt()
                val left = (w - iconSize) / 2
                val top = (h - iconSize) / 2
                drawable.setBounds(left, top, left + iconSize, top + iconSize)
                drawable.draw(canvas)
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        strokeWidthPx = strokeWidthPx.coerceAtLeast(1f)
        clearPaint.strokeWidth = strokeWidthPx

        clipPath.reset()
        clipPath.addRoundRect(
            RectF(0f, 0f, w.toFloat(), h.toFloat()),
            cornerRadiusPx, cornerRadiusPx,
            Path.Direction.CW
        )

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        gradientPaint.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            Color.parseColor("#3E7BFA"), Color.parseColor("#1E4FD1"),
            Shader.TileMode.CLAMP
        )
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), gradientPaint)
        val customDrawer = onDrawFoilContent
        if (customDrawer != null) customDrawer(canvas, w, h) else drawDefaultFoilContent(canvas, w, h)
        canvas.restore()

        foilBitmap = bitmap
        foilCanvas = canvas
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (isRevealed) return
        foilBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isRevealed) return false
        val canvas = foilCanvas ?: return false

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                scratchPath.reset()
                scratchPath.moveTo(event.x, event.y)
                lastX = event.x
                lastY = event.y
                trackErasedBounds(event.x, event.y)
            }
            MotionEvent.ACTION_MOVE -> {
                val midX = (lastX + event.x) / 2f
                val midY = (lastY + event.y) / 2f
                scratchPath.quadTo(lastX, lastY, midX, midY)
                canvas.drawPath(scratchPath, clearPaint)
                scratchPath.reset()
                scratchPath.moveTo(midX, midY)
                lastX = event.x
                lastY = event.y
                trackErasedBounds(event.x, event.y)
                invalidate()
                maybeReveal()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                canvas.drawPath(scratchPath, clearPaint)
                invalidate()
                maybeReveal()
            }
        }
        return true
    }

    private fun trackErasedBounds(x: Float, y: Float) {
        val r = strokeWidthPx / 2f
        val left = x - r
        val top = y - r
        val right = x + r
        val bottom = y + r
        if (!hasErased) {
            erasedBounds.set(left, top, right, bottom)
            hasErased = true
        } else {
            erasedBounds.set(
                min(erasedBounds.left, left),
                min(erasedBounds.top, top),
                max(erasedBounds.right, right),
                max(erasedBounds.bottom, bottom)
            )
        }
    }

    private fun maybeReveal() {
        if (width == 0 || height == 0 || !hasErased) return
        val erasedArea = erasedBounds.width() * erasedBounds.height()
        val totalArea = (width * height).toFloat()
        val ratio = (erasedArea / totalArea).coerceIn(0f, 1f)
        if (ratio >= scratchThreshold) {
            isRevealed = true
            visibility = GONE
            onRevealListener?.invoke()
        }
    }


}