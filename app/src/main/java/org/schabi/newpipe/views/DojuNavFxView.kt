package org.schabi.newpipe.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.graphics.PathParser
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * DOJU bottom navigation effects, recreated from the reference video:
 * a small coloured droplet appears on top of the newly selected icon,
 * melts down and fills it with that tab's colour while a halftone dot
 * field spreads in a rectangle behind it. The previous tab's fill
 * retreats back into a droplet on top of its icon. Inactive icons stay
 * white outlines. Drawn as a non-clickable overlay above the real
 * BottomNavigationView, so taps and checked state stay untouched.
 */
class DojuNavFxView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val tabColors = intArrayOf(
        Color.rgb(167, 139, 250), // home, violet
        Color.rgb(56, 189, 248),  // feed, blue
        Color.rgb(251, 113, 133), // live, pink
        Color.rgb(250, 204, 21),  // bookmarks, yellow
        Color.rgb(45, 212, 191)   // menu, teal
    )

    // Filled versions of the menu icons, in a 24x24 viewport.
    private val iconPaths: List<Path> = listOf(
        "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z",
        "M12,2 L13.9,10.1 L22,12 L13.9,13.9 L12,22 L10.1,13.9 L2,12 L10.1,10.1 Z",
        "M21,6h-7.59l3.29,-3.29L16,2l-4,4 -4,-4 -0.71,0.71L10.59,6L3,6c-1.1,0 -2,0.89 -2,2v12c0,1.1 0.9,2 2,2h18c1.1,0 2,-0.9 2,-2L23,8c0,-1.11 -0.9,-2 -2,-2zM21,20L3,20L3,8h18v12zM9,10v8l7,-4z",
        "M7,3.4 h10 a2.2,2.2 0 0 1 2.2,2.2 V21.2 L12,16.9 4.8,21.2 V5.6 A2.2,2.2 0 0 1 7,3.4 z",
        "M4,6.6 h16 M4,12 h16 M4,17.4 h16"
    ).map { PathParser.createPathFromPathData(it) }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var selected = 0
    private var fromIndex = -1
    private var animProgress = 1f
    private var animator: ValueAnimator? = null

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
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
            duration = 720
            interpolator = DecelerateInterpolator(1.25f)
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

    /** Halftone rectangle behind the icon, dots fading towards the edges. */
    private fun drawHalftone(canvas: Canvas, cx: Float, cy: Float,
                             color: Int, strength: Float, density: Float) {
        if (strength <= 0f) return
        val halfW = 34f * density
        val halfH = 25f * density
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
                    val falloff = 1f - dist
                    paint.alpha = (215 * falloff * strength).toInt()
                    canvas.drawCircle(x, y, 1.5f * density, paint)
                }
                x += spacing
            }
            y += spacing
            row++
        }
        paint.alpha = 255
    }

    private fun drawFilledIcon(canvas: Canvas, index: Int, cx: Float, cy: Float,
                               color: Int, scalePop: Float, alpha: Int, density: Float) {
        val iconSize = 26f * density * scalePop
        val scale = iconSize / 24f
        canvas.save()
        canvas.translate(cx - 12f * scale, cy - 12f * scale)
        canvas.scale(scale, scale)
        paint.color = color
        paint.alpha = alpha
        if (index == 4) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.6f
            paint.strokeCap = Paint.Cap.ROUND
        } else {
            paint.style = Paint.Style.FILL
        }
        canvas.drawPath(iconPaths[index], paint)
        canvas.restore()
        paint.alpha = 255
        paint.style = Paint.Style.FILL
    }

    /** Droplet sitting on top of an icon; [size] 0..1 grows it. */
    private fun drawDroplet(canvas: Canvas, cx: Float, cy: Float,
                            color: Int, size: Float, density: Float) {
        if (size <= 0f) return
        val w = (3f + 5f * size) * density
        val h = (5f + 9f * size) * density
        val top = cy - 17f * density
        paint.style = Paint.Style.FILL
        paint.color = color
        val drop = Path().apply {
            moveTo(cx, top)
            cubicTo(cx + w, top + h * 0.45f, cx + w * 0.8f, top + h, cx, top + h)
            cubicTo(cx - w * 0.8f, top + h, cx - w, top + h * 0.45f, cx, top)
            close()
        }
        canvas.drawPath(drop, paint)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (selected < 0 || width == 0 || height == 0) return
        val density = resources.displayMetrics.density
        val cy = height / 2f
        val t = animProgress

        // Previous tab: fill retreats, droplet reappears on top, then fades.
        if (fromIndex >= 0 && t < 1f) {
            val out = phase(0f, 0.55f, t)
            val fx = centerX(fromIndex)
            drawHalftone(canvas, fx, cy, tabColors[fromIndex], 1f - out, density)
            drawFilledIcon(canvas, fromIndex, fx, cy, tabColors[fromIndex],
                1f - 0.15f * out, (255 * (1f - out)).toInt(), density)
            drawDroplet(canvas, fx, cy, tabColors[fromIndex],
                sin(out * Math.PI).toFloat(), density)
        }

        // New tab: droplet lands on top, melts into a full-colour fill,
        // halftone spreads behind it, then a small settle pop.
        val cx = centerX(selected)
        val color = tabColors[selected]
        val dropIn = phase(0f, 0.38f, t)
        val fill = phase(0.30f, 0.72f, t)
        val dots = phase(0.42f, 0.85f, t)
        drawHalftone(canvas, cx, cy, color, dots, density)
        if (fill > 0f) {
            val pop = 0.82f + 0.30f * fill - 0.12f * phase(0.72f, 1f, t)
            drawFilledIcon(canvas, selected, cx, cy, color, pop,
                (255 * fill).toInt(), density)
        }
        // Droplet is biggest just before the fill takes over, then merges away.
        val dropSize = sin(min(1f, dropIn * 0.5f + fill * 0.5f) * Math.PI).toFloat()
        if (t < 1f) {
            drawDroplet(canvas, cx, cy, color, dropSize, density)
        }
    }
}
