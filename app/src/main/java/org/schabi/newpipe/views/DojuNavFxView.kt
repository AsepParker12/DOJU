package org.schabi.newpipe.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.PathParser
import org.schabi.newpipe.util.ThemeHelper
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * DOJU bottom navigation, recreated from the reference video: icons only.
 * The colour of the active icon leaves it as a droplet, jumps out of the bar,
 * flies to the tapped tab and dives into its icon, filling it over a halftone
 * dot field while the bar gives a small jolt. The view is taller than the bar
 * so the droplet has room to fly; it never takes touches, those reach the
 * real BottomNavigationView underneath.
 */
class DojuNavFxView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    /** Called each frame with the bar's jolt: offset in pixels and tilt in degrees. */
    fun interface BarMotionListener {
        fun onBarMotion(offsetY: Float, rotation: Float)
    }

    var barMotionListener: BarMotionListener? = null

    private val tabColors = intArrayOf(
        Color.rgb(167, 139, 250), // home, violet
        Color.rgb(41, 182, 246), // feed, blue
        Color.rgb(251, 113, 133), // live, pink
        Color.rgb(251, 180, 24), // shorts, yellow
        Color.rgb(34, 197, 154) // menu, teal
    )

    private val filledPaths: List<Path> = listOf(
        "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z",
        "M12,2 L13.9,10.1 L22,12 L13.9,13.9 L12,22 L10.1,13.9 L2,12 L10.1,10.1 Z",
        "M3,6h6L7,3l1,-1 4,4 4,-4 1,1 -2,3h6a2,2 0 0 1 2,2v12a2,2 0 0 1 -2,2H3" +
            "a2,2 0 0 1 -2,-2V8a2,2 0 0 1 2,-2z M9,10v8l7,-4z",
        "M7,2h10a3,3 0 0 1 3,3v14a3,3 0 0 1 -3,3H7a3,3 0 0 1 -3,-3V5a3,3 0 0 1 3,-3z" +
            " M10,8v8l6,-4z",
        "M4,6.6 h16 M4,12 h16 M4,17.4 h16"
    ).map { data ->
        PathParser.createPathFromPathData(data).apply { fillType = Path.FillType.EVEN_ODD }
    }

    private val outlinePaths: List<Path> = listOf(
        "M4,11 L12,4 L20,11 M6.5,9.8 L6.5,20 L17.5,20 L17.5,9.8 M10,20 L10,14.5 L14,14.5 L14,20",
        "M12,3 L13.8,10.2 L21,12 L13.8,13.8 L12,21 L10.2,13.8 L3,12 L10.2,10.2 Z",
        "M8.5,4 L12,7.5 L15.5,4 M4,8.5 L20,8.5 L20,20 L4,20 Z M10.5,11.5 L15,14.2 L10.5,17 Z",
        "M7,3h10a2,2 0 0 1 2,2v14a2,2 0 0 1 -2,2H7a2,2 0 0 1 -2,-2V5a2,2 0 0 1 2,-2z" +
            " M10,8.5v7l5.5,-3.5z",
        "M4,6.6 h16 M4,12 h16 M4,17.4 h16"
    ).map { PathParser.createPathFromPathData(it) }

    private val idleColor =
        if (ThemeHelper.isLightThemeSelected(context)) {
            Color.rgb(40, 36, 46)
        } else {
            Color.rgb(225, 224, 230)
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dropPath = Path()
    private val density = resources.displayMetrics.density

    private var selected = 0
    private var fromIndex = -1
    private var progress = 1f
    private var animator: ValueAnimator? = null

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /** Move the highlight to [index]; -1 clears it (no tab selected). */
    fun setSelectedTab(index: Int) {
        if (index == selected) return
        animator?.cancel()
        fromIndex = selected
        selected = index
        if (index < 0) {
            progress = 1f
            moveBar(0f, 0f)
            invalidate()
            return
        }
        progress = 0f
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = DURATION_MS
            interpolator = LinearInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                jolt()
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        progress = 1f
        super.onDetachedFromWindow()
    }

    private fun jolt() {
        val hit = phase(LAND, 1f, progress)
        val wave = sin(hit * PI * 2).toFloat() * (1f - hit)
        val side = if (selected < 2) -1f else 1f
        moveBar(wave * 6f * density, wave * 1.6f * side)
    }

    private fun moveBar(offsetY: Float, rotation: Float) {
        barMotionListener?.onBarMotion(offsetY, rotation)
        translationY = offsetY
        pivotX = width / 2f
        pivotY = height - BAR_HEIGHT * density / 2f
        this.rotation = rotation
    }

    private fun phase(from: Float, to: Float, t: Float): Float =
        min(1f, max(0f, (t - from) / (to - from)))

    private fun centerX(index: Int): Float = width / tabColors.size * (index + 0.5f)

    private fun iconY(): Float = height - BAR_HEIGHT * density / 2f

    override fun draw(canvas: Canvas) {
        // The bar's BlurView captures the screen into a software canvas; drawing
        // there would smear these icons into the blur behind them.
        if (!canvas.isHardwareAccelerated) return
        super.draw(canvas)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        val t = progress
        val cy = iconY()
        val moving = t < 1f && selected >= 0

        if (moving && fromIndex >= 0) {
            drawHalftone(canvas, centerX(fromIndex), cy, tabColors[fromIndex],
                1f - phase(0f, 0.25f, t), 1f)
        }
        if (selected >= 0) {
            val spread = phase(LAND - 0.06f, 0.92f, t)
            drawHalftone(canvas, centerX(selected), cy, tabColors[selected],
                if (moving) spread else 1f, if (moving) 0.4f + 0.6f * spread else 1f)
        }

        for (i in tabColors.indices) {
            val cx = centerX(i)
            val isTarget = i == selected
            val isLeaving = moving && i == fromIndex
            val fill = when {
                isTarget -> if (moving) phase(LAND - 0.04f, LAND + 0.1f, t) else 1f
                isLeaving -> 1f - phase(0f, 0.2f, t)
                else -> 0f
            }
            // Squash on impact, then spring back.
            val hit = if (isTarget && moving) phase(LAND, 1f, t) else 0f
            val squash = sin(hit * PI * 3).toFloat() * (1f - hit) * 0.28f
            if (fill < 1f) {
                drawIcon(canvas, i, cx, cy, idleColor, false, 1f, 1f, 1f - fill)
            }
            if (fill > 0f) {
                val scale = 0.6f + 0.52f * fill
                drawIcon(canvas, i, cx, cy + squash * 10f * density, tabColors[i], true,
                    scale * (1f + squash), scale * (1f - squash), fill)
            }
        }

        if (moving) {
            drawFlight(canvas, t, cy)
            drawSplash(canvas, t, cy)
        }
    }

    /** Point on the jump from the old icon to the new one, [s] in 0..1. */
    private fun flightPoint(s: Float, cy: Float): PointF {
        val endX = centerX(selected)
        val startX = if (fromIndex >= 0) centerX(fromIndex) else endX
        val startY = cy - 8f * density
        val endY = cy - 4f * density
        val peakY = cy - PEAK * density
        val u = 1f - s
        // Cubic curve: straight up out of the old icon, straight down into the new one.
        val x = u * u * u * startX + 3 * u * u * s * startX +
            3 * u * s * s * endX + s * s * s * endX
        val y = u * u * u * startY + 3 * u * u * s * peakY +
            3 * u * s * s * peakY + s * s * s * endY
        return PointF(x, y)
    }

    private fun drawFlight(canvas: Canvas, t: Float, cy: Float) {
        if (t >= LAND + 0.06f) return
        val s = phase(TAKEOFF, LAND, t)
        val from = if (fromIndex >= 0) tabColors[fromIndex] else tabColors[selected]
        val color = ColorUtils.blendARGB(from, tabColors[selected], s)
        val head = flightPoint(s, cy)
        val size = min(phase(0f, TAKEOFF + 0.06f, t), 1f - phase(LAND, LAND + 0.06f, t))
        if (size <= 0f) return
        val radius = 6.5f * density * size

        // Dotted tail trailing behind the droplet.
        paint.style = Paint.Style.FILL
        paint.color = color
        for (k in 1..5) {
            val back = s - k * 0.028f
            if (back <= 0f) break
            val p = flightPoint(back, cy)
            canvas.drawCircle(p.x, p.y, radius * (0.6f - k * 0.09f), paint)
        }

        // Teardrop: round head leading, tip pointing back along the path.
        val behind = flightPoint(max(0f, s - 0.03f), cy)
        val ahead = flightPoint(min(1f, s + 0.03f), cy)
        val angle = atan2(ahead.y - behind.y, ahead.x - behind.x)
        dropPath.reset()
        dropPath.moveTo(-radius * 2.6f, 0f)
        dropPath.quadTo(-radius * 0.7f, -radius, 0f, -radius)
        dropPath.arcTo(-radius, -radius, radius, radius, -90f, 180f, false)
        dropPath.quadTo(-radius * 0.7f, radius, -radius * 2.6f, 0f)
        dropPath.close()
        canvas.save()
        canvas.translate(head.x, head.y)
        canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
        canvas.drawPath(dropPath, paint)
        canvas.restore()
    }

    /** Small drops thrown up where the droplet hits the icon. */
    private fun drawSplash(canvas: Canvas, t: Float, cy: Float) {
        val s = phase(LAND, LAND + 0.22f, t)
        if (s <= 0f || s >= 1f) return
        paint.style = Paint.Style.FILL
        paint.color = tabColors[selected]
        val cx = centerX(selected)
        for (k in 0 until 6) {
            val angle = PI * (1.12 + k * 0.152)
            val reach = (12f + 20f * s) * density
            canvas.drawCircle(
                cx + (cos(angle) * reach).toFloat(),
                cy + (sin(angle) * reach).toFloat() + 10f * s * s * density,
                2.2f * density * (1f - s), paint)
        }
    }

    private fun drawHalftone(canvas: Canvas, cx: Float, cy: Float, color: Int,
                             strength: Float, grow: Float) {
        if (strength <= 0f) return
        val halfW = 31f * density * grow
        val halfH = 30f * density * grow
        val spacing = 5.2f * density
        paint.style = Paint.Style.FILL
        paint.color = color
        var x = cx - spacing * 6
        while (x <= cx + spacing * 6) {
            var y = cy - spacing * 5
            while (y <= cy + spacing * 5) {
                val dx = (x - cx) / halfW
                val dy = (y - cy) / halfH
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < 1f) {
                    paint.alpha = (230 * (1f - dist * dist) * strength).toInt()
                    canvas.drawCircle(x, y, (1.9f - dist) * density, paint)
                }
                y += spacing
            }
            x += spacing
        }
        paint.alpha = 255
    }

    private fun drawIcon(canvas: Canvas, index: Int, cx: Float, cy: Float, color: Int,
                         filled: Boolean, scaleX: Float, scaleY: Float, alpha: Float) {
        val unit = density * ICON_SIZE / 24f
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(unit * scaleX, unit * scaleY)
        canvas.translate(-12f, -12f)
        paint.color = color
        paint.alpha = (255 * alpha).toInt()
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        if (filled && index != 4) {
            paint.style = Paint.Style.FILL
            canvas.drawPath(filledPaths[index], paint)
        } else {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = if (filled) 2.8f else 1.8f
            canvas.drawPath(outlinePaths[index], paint)
        }
        canvas.restore()
        paint.alpha = 255
        paint.style = Paint.Style.FILL
    }

    private companion object {
        const val DURATION_MS = 900L
        const val TAKEOFF = 0.12f
        const val LAND = 0.66f
        const val BAR_HEIGHT = 64f
        const val PEAK = 118f
        const val ICON_SIZE = 25f
    }
}
