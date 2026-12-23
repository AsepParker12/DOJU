package org.schabi.newpipe

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.max
import kotlin.math.min

/**
 * DOJU opening animation, recreated natively from the DOJU logo video:
 * a thick orange ribbon sweeps diagonally over cream, the DOJU wordmark
 * rises tilted and settles in the centre, the background flips orange,
 * then cream ribbons sweep the corners while the wordmark holds.
 * The video runs 5 seconds; this runs about 2 so opening the app
 * never feels like waiting for an advert.
 */
class DojuSplashView(context: Context) : View(context) {

    private val cream = Color.rgb(247, 243, 227)
    private val orange = Color.rgb(239, 116, 56)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private var progress = 0f
    private var animator: ValueAnimator? = null
    var onFinished: (() -> Unit)? = null

    fun start() {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = DURATION_MS
            interpolator = DecelerateInterpolator(1.15f)
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    onFinished?.invoke()
                }
            })
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    private fun phase(from: Float, to: Float): Float =
        min(1f, max(0f, (progress - from) / (to - from)))

    private fun ease(t: Float): Float = 1f - (1f - t) * (1f - t) * (1f - t)

    private fun drawRibbon(canvas: Canvas, path: Path, fraction: Float,
                           color: Int, widthPx: Float) {
        if (fraction <= 0f) return
        val measure = PathMeasure(path, false)
        val segment = Path()
        measure.getSegment(0f, measure.length * min(1f, fraction), segment, true)
        paint.color = color
        paint.strokeWidth = widthPx
        canvas.drawPath(segment, paint)
    }

    /** DOJU wordmark as chunky rounded strokes, same shapes as the launcher icon. */
    private fun drawWordmark(canvas: Canvas, cx: Float, cy: Float,
                             widthPx: Float, color: Int) {
        // Design space matches ic_launcher_foreground: letters span x 11..88, y 38..70.
        val scale = widthPx / 77f
        canvas.save()
        canvas.translate(cx - 49.5f * scale, cy - 54f * scale)
        canvas.scale(scale, scale)
        paint.color = color
        paint.strokeWidth = 7.5f
        val d = Path().apply {
            moveTo(15f, 42f); lineTo(15f, 66f)
            moveTo(15f, 42f); lineTo(21f, 42f)
            arcTo(12f, 42f, 30f, 66f, -90f, 180f, false)
            lineTo(15f, 66f)
        }
        val o = Path().apply { addOval(31f, 42f, 47f, 66f, Path.Direction.CW) }
        val j = Path().apply {
            moveTo(60f, 42f); lineTo(60f, 59f)
            arcTo(48f, 53f, 60f, 65f, 0f, 180f, false)
        }
        val u = Path().apply {
            moveTo(68f, 42f); lineTo(68f, 58f)
            arcTo(68f, 50f, 84f, 66f, 180f, -180f, false)
            lineTo(84f, 42f)
        }
        canvas.drawPath(d, paint)
        canvas.drawPath(o, paint)
        canvas.drawPath(j, paint)
        canvas.drawPath(u, paint)
        canvas.restore()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w == 0f || h == 0f) return

        val flip = ease(phase(0.42f, 0.56f))
        canvas.drawColor(cream)
        if (flip > 0f) {
            // Orange wipes in diagonally from the lower left, like the video.
            val wipe = Path().apply {
                val reach = (w + h) * flip
                moveTo(0f, h)
                lineTo(0f, h - reach)
                lineTo(reach, h)
                close()
            }
            paint.style = Paint.Style.FILL
            paint.color = orange
            canvas.drawPath(wipe, paint)
            paint.style = Paint.Style.STROKE
        }

        // Phase 1: orange ribbon sweeping up diagonally.
        val ribbon = Path().apply {
            moveTo(-0.25f * w, 0.82f * h)
            cubicTo(0.15f * w, 0.62f * h, 0.45f * w, 0.42f * h, 1.15f * w, 0.08f * h)
        }
        drawRibbon(canvas, ribbon, ease(phase(0f, 0.42f)) * (1f - flip),
            orange, 0.16f * w)

        // Wordmark: rises tilted from lower left, settles centre, colour flips.
        val rise = ease(phase(0.08f, 0.48f))
        val settle = ease(phase(0.56f, 0.8f))
        val cx = w * (0.30f + 0.20f * rise)
        val cy = h * (0.66f - 0.16f * rise)
        val wordWidth = w * (0.95f - 0.52f * rise) * (1f + 0.04f * settle * (1f - settle) * 4f)
        val wordColor = if (flip < 0.5f) orange else cream
        canvas.save()
        canvas.rotate(-16f * (1f - rise), cx, cy)
        drawWordmark(canvas, cx, cy, wordWidth, wordColor)
        canvas.restore()

        // Phase 2: cream ribbons sweeping the corners over orange.
        val topRibbon = Path().apply {
            moveTo(0.58f * w, -0.06f * h)
            cubicTo(0.72f * w, 0.08f * h, 0.84f * w, 0.14f * h, 1.12f * w, 0.10f * h)
        }
        drawRibbon(canvas, topRibbon, ease(phase(0.56f, 0.88f)), cream, 0.075f * w)
        val bottomRibbon = Path().apply {
            moveTo(-0.08f * w, 0.86f * h)
            cubicTo(0.14f * w, 0.80f * h, 0.22f * w, 0.72f * h, 0.34f * w, 0.60f * h)
        }
        drawRibbon(canvas, bottomRibbon, ease(phase(0.62f, 0.95f)), cream, 0.075f * w)
    }

    companion object {
        const val DURATION_MS = 2000L
    }
}
