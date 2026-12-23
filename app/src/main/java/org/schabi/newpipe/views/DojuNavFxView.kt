package org.schabi.newpipe.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.graphics.PathParser
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * DOJU bottom navigation, Alqurany style with the reference video's
 * animation: a light glass capsule bar, a dark indicator capsule that
 * slides to the active tab, icon plus label per tab. On selection a
 * coloured droplet rises above the icon, falls back and melts into it,
 * filling it with the tab colour over a halftone dot field, while the
 * previous tab's fill retreats. Drawn as a non-clickable overlay above
 * the real BottomNavigationView (whose own icons are transparent), so
 * taps, checked state and accessibility stay untouched.
 */
class DojuNavFxView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val tabColors = intArrayOf(
        Color.rgb(139, 92, 246),  // home, violet
        Color.rgb(14, 165, 233),  // feed, blue
        Color.rgb(244, 63, 94),   // live, pink
        Color.rgb(234, 179, 8),   // bookmarks, yellow
        Color.rgb(20, 184, 166)   // menu, teal
    )

    private val filledPaths: List<Path> = listOf(
        "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z",
        "M12,2 L13.9,10.1 L22,12 L13.9,13.9 L12,22 L10.1,13.9 L2,12 L10.1,10.1 Z",
        "M21,6h-7.59l3.29,-3.29L16,2l-4,4 -4,-4 -0.71,0.71L10.59,6L3,6c-1.1,0 -2,0.89 -2,2v12c0,1.1 0.9,2 2,2h18c1.1,0 2,-0.9 2,-2L23,8c0,-1.11 -0.9,-2 -2,-2zM21,20L3,20L3,8h18v12zM9,10v8l7,-4z",
        "M7,3.4 h10 a2.2,2.2 0 0 1 2.2,2.2 V21.2 L12,16.9 4.8,21.2 V5.6 A2.2,2.2 0 0 1 7,3.4 z",
        "M4,6.6 h16 M4,12 h16 M4,17.4 h16"
    ).map { PathParser.createPathFromPathData(it) }

    private val outlinePaths: List<Path> = listOf(
        "M4,11 L12,4 L20,11 M6.5,9.8 L6.5,20 L17.5,20 L17.5,9.8 M10,20 L10,14.5 L14,14.5 L14,20",
        "M12,3 L13.8,10.2 L21,12 L13.8,13.8 L12,21 L10.2,13.8 L3,12 L10.2,10.2 Z",
        "M8.5,4 L12,7.5 L15.5,4 M4,8.5 L20,8.5 L20,20 L4,20 Z M10.5,11.5 L15,14.2 L10.5,17 Z",
        "M7,3.8 L17,3.8 L17,20.5 L12,16.8 L7,20.5 Z",
        "M4,6.6 h16 M4,12 h16 M4,17.4 h16"
    ).map { PathParser.createPathFromPathData(it) }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private var labels: List<String> = listOf("Home", "Feed", "Live", "Saved", "Menu")
    private var selected = 0
    private var fromIndex = -1
    private var animProgress = 1f
    private var animator: ValueAnimator? = null

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setLabels(newLabels: List<String>) {
        if (newLabels.size == tabColors.size) {
            labels = newLabels
            invalidate()
        }
    }

    /** Move the highlight to [index]; -1 clears it (no tab selected). */
    fun setSelectedTab(index: Int) {
        if (index == selected && animProgress >= 1f) return
        if (index < 0) {
            selected = -1
            animator?.cancel()
            animProgress = 1f
            invalidate()
            return
        }
        fromIndex = if (selected < 0 || selected == index) -1 else selected
        selected = index
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 820
            interpolator = DecelerateInterpolator(1.2f)
            addUpdateListener {
                animProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    private fun centerX(index: Int): Float = width * (index + 0.5f) / tabColors.size

    private fun phase(from: Float, to: Float, t: Float): Float =
        min(1f, max(0f, (t - from) / (to - from)))

    private fun drawHalftone(canvas: Canvas, cx: Float, cy: Float,
                             color: Int, strength: Float, density: Float) {
        if (strength <= 0f) return
        val halfW = 30f * density
        val halfH = 22f * density
        val spacing = 5.5f * density
        paint.style = Paint.Style.FILL
        paint.color = color
        var y = cy - halfH
        var row = 0
        while (y <= cy + halfH) {
            var x = cx - halfW + if (row % 2 == 0) 0f else spacing / 2f
            while (x <= cx + halfW) {
                val dx = (x - cx) / halfW
                val dy = (y - cy) / halfH
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < 1f) {
                    paint.alpha = (200 * (1f - dist) * strength).toInt()
                    canvas.drawCircle(x, y, 1.5f * density, paint)
                }
                x += spacing
            }
            y += spacing
            row++
        }
        paint.alpha = 255
    }

    private fun drawIcon(canvas: Canvas, index: Int, cx: Float, cy: Float,
                         color: Int, filled: Boolean, scalePop: Float,
                         alpha: Int, density: Float) {
        val iconSize = 24f * density * scalePop
        val scale = iconSize / 24f
        canvas.save()
        canvas.translate(cx - 12f * scale, cy - 12f * scale)
        canvas.scale(scale, scale)
        paint.color = color
        paint.alpha = alpha
        if (filled && index != 4) {
            paint.style = Paint.Style.FILL
            canvas.drawPath(filledPaths[index], paint)
        } else {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = if (filled) 2.6f else 1.8f
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            canvas.drawPath(if (filled) filledPaths[index] else outlinePaths[index], paint)
        }
        canvas.restore()
        paint.alpha = 255
        paint.style = Paint.Style.FILL
    }

    /** Droplet whose tip is at [tipY]; [size] 0..1 grows it. */
    private fun drawDroplet(canvas: Canvas, cx: Float, tipY: Float,
                            color: Int, size: Float, density: Float) {
        if (size <= 0f) return
        val w = (2.5f + 4.5f * size) * density
        val h = (5f + 9f * size) * density
        paint.style = Paint.Style.FILL
        paint.color = color
        val drop = Path().apply {
            moveTo(cx, tipY)
            cubicTo(cx + w, tipY + h * 0.45f, cx + w * 0.8f, tipY + h, cx, tipY + h)
            cubicTo(cx - w * 0.8f, tipY + h, cx - w, tipY + h * 0.45f, cx, tipY)
            close()
        }
        canvas.drawPath(drop, paint)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        val density = resources.displayMetrics.density
        val t = animProgress
        val iconCy = 23f * density
        val labelY = 53f * density
        val itemW = width / tabColors.size.toFloat()

        // Dark indicator capsule sliding to the active tab (Alqurany style).
        if (selected >= 0) {
            val slide = phase(0f, 0.62f, t)
            val startCx = if (fromIndex >= 0) centerX(fromIndex) else centerX(selected)
            val cx = startCx + (centerX(selected) - startCx) * slide
            val inset = 6f * density
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(23, 18, 26)
            canvas.drawRoundRect(
                RectF(cx - itemW / 2f + inset, inset,
                    cx + itemW / 2f - inset, height - inset),
                26f * density, 26f * density, paint)
        }

        // Halftone behind the active icon, spreading as the fill lands.
        if (selected >= 0) {
            val dots = if (t >= 1f) 1f else phase(0.45f, 0.9f, t)
            drawHalftone(canvas, centerX(selected), iconCy,
                tabColors[selected], dots, density)
            if (fromIndex >= 0 && t < 1f) {
                drawHalftone(canvas, centerX(fromIndex), iconCy,
                    tabColors[fromIndex], 1f - phase(0f, 0.5f, t), density)
            }
        }

        // Icons and labels for every tab.
        textPaint.textSize = 10.5f * density
        for (i in tabColors.indices) {
            val cx = centerX(i)
            val isActive = i == selected
            val isLeaving = i == fromIndex && t < 1f
            when {
                isActive -> {
                    val fill = if (t >= 1f) 1f else phase(0.38f, 0.78f, t)
                    // Icon lifts a little as the droplet lands, then settles.
                    val lift = if (t >= 1f) 0f
                        else sin(phase(0.3f, 1f, t) * Math.PI).toFloat() * 3f * density
                    if (fill < 1f) {
                        drawIcon(canvas, i, cx, iconCy, Color.WHITE, false,
                            1f, (255 * (1f - fill)).toInt(), density)
                    }
                    if (fill > 0f) {
                        val pop = 0.85f + 0.27f * fill - 0.12f * phase(0.78f, 1f, t)
                        drawIcon(canvas, i, cx, iconCy - lift, tabColors[i], true,
                            pop, (255 * fill).toInt(), density)
                    }
                    textPaint.color = Color.WHITE
                }
                isLeaving -> {
                    val out = phase(0f, 0.55f, t)
                    drawIcon(canvas, i, cx, iconCy, Color.rgb(138, 127, 141), false,
                        1f, (255 * out).toInt(), density)
                    drawIcon(canvas, i, cx, iconCy, tabColors[i], true,
                        1f - 0.15f * out, (255 * (1f - out)).toInt(), density)
                    textPaint.color = Color.rgb(138, 127, 141)
                }
                else -> {
                    drawIcon(canvas, i, cx, iconCy, Color.rgb(138, 127, 141), false,
                        1f, 255, density)
                    textPaint.color = Color.rgb(138, 127, 141)
                }
            }
            canvas.drawText(labels[i], cx, labelY, textPaint)
        }

        if (t < 1f && selected >= 0) {
            // Droplet rises above the new icon, hangs, then falls and melts in.
            val rise = phase(0f, 0.42f, t)
            val fall = phase(0.42f, 0.72f, t)
            val cx = centerX(selected)
            val startTip = iconCy - 13f * density
            val peakTip = 1f * density
            val tipY = if (fall <= 0f) {
                startTip + (peakTip - startTip) * rise
            } else {
                peakTip + (startTip - peakTip) * fall
            }
            val size = sin(min(1f, rise * 0.55f + fall * 0.45f) * Math.PI).toFloat()
            drawDroplet(canvas, cx, tipY, tabColors[selected],
                max(size, 0.25f * rise * (1f - fall)), density)
            // Leaving tab: droplet rises off its icon and fades.
            if (fromIndex >= 0) {
                val out = phase(0f, 0.55f, t)
                drawDroplet(canvas, centerX(fromIndex),
                    iconCy - 13f * density - out * 12f * density,
                    tabColors[fromIndex], sin(out * Math.PI).toFloat() * 0.8f, density)
            }
        }
    }
}
