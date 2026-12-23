package org.schabi.newpipe.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.graphics.PathParser
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * DOJU bottom navigation effects, recreated from the reference video:
 * a coloured droplet hops from the old tab to the new one, a halftone
 * dot field glows behind the active tab, and the active icon fills
 * with that tab's colour. Drawn as a non-clickable overlay above the
 * real BottomNavigationView, so taps, checked state and accessibility
 * stay exactly as they were.
 */
class DojuNavFxView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val tabColors = intArrayOf(
        Color.rgb(139, 124, 255), // home, violet
        Color.rgb(56, 189, 248),  // feed, blue
        Color.rgb(251, 113, 133), // live, pink
        Color.rgb(250, 204, 21),  // bookmarks, yellow
        Color.rgb(45, 212, 191)   // menu, teal
    )

    // Same path data as the menu icons, in a 24x24 viewport.
    private val iconPaths: List<Path> = listOf(
        "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z",
        "M12,2 L13.9,10.1 L22,12 L13.9,13.9 L12,22 L10.1,13.9 L2,12 L10.1,10.1 Z",
        "M21,6h-7.59l3.29,-3.29L16,2l-4,4 -4,-4 -0.71,0.71L10.59,6L3,6c-1.1,0 -2,0.89 -2,2v12c0,1.1 0.9,2 2,2h18c1.1,0 2,-0.9 2,-2L23,8c0,-1.11 -0.9,-2 -2,-2zM21,20L3,20L3,8h18v12zM9,10v8l7,-4z",
        "M7,3.4 h10 a2.2,2.2 0 0 1 2.2,2.2 V21.2 L12,16.9 4.8,21.2 V5.6 A2.2,2.2 0 0 1 7,3.4 z",
        "M4,6.6 h16 M4,12 h16 M4,17.4 h16"
    ).map { PathParser.createPathFromPathData(it) }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var selected = 0
    private var fromIndex = 0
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
        fromIndex = if (selected < 0) index else selected
        selected = index
        animator?.cancel()
        if (fromIndex == index) {
            animProgress = 1f
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 560
            interpolator = DecelerateInterpolator(1.4f)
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

    private fun blend(a: Int, b: Int, t: Float): Int {
        fun ch(shift: Int): Int {
            val av = (a shr shift) and 0xFF
            val bv = (b shr shift) and 0xFF
            return (av + (bv - av) * t).toInt()
        }
        return Color.rgb(ch(16), ch(8), ch(0))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (selected < 0 || width == 0 || height == 0) return
        val density = resources.displayMetrics.density
        val cy = height / 2f
        val targetX = centerX(selected)
        val color = tabColors[selected]
        val t = animProgress

        // Halftone dot field behind the active tab, fading out with distance.
        val glowRadius = 34f * density
        val spacing = 7f * density
        val dotPaint = paint
        dotPaint.style = Paint.Style.FILL
        var row = -5
        while (row <= 5) {
            var col = -5
            while (col <= 5) {
                val dx = col * spacing + if (row % 2 == 0) 0f else spacing / 2f
                val dy = row * spacing
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < glowRadius) {
                    val falloff = 1f - dist / glowRadius
                    dotPaint.color = color
                    dotPaint.alpha = (150 * falloff * falloff * t).toInt()
                    canvas.drawCircle(targetX + dx, cy + dy,
                        max(0.6f, 2.1f * density * falloff), dotPaint)
                }
                col++
            }
            row++
        }
        dotPaint.alpha = 255

        // Droplet hopping from the old tab to the new one along an arc.
        if (t < 1f && fromIndex != selected) {
            val startX = centerX(fromIndex)
            val hop = sin(t * Math.PI).toFloat()
            val dropX = startX + (targetX - startX) * t
            val dropY = cy - 14f * density - hop * 26f * density
            val dropColor = blend(tabColors[fromIndex], color, t)
            val r = (5.5f + 2.5f * hop) * density
            // Teardrop: circle with a tail pointing back along the travel arc.
            val dir = if (targetX > startX) 1f else -1f
            val tailX = dropX - dir * r * (1.1f + hop)
            val tailY = dropY + r * 0.9f
            val drop = Path().apply {
                moveTo(tailX, tailY)
                quadTo(dropX - dir * r * 0.2f, dropY - r * 1.15f, dropX + dir * r, dropY)
                quadTo(dropX + dir * r * 0.4f, dropY + r * 1.1f, tailX, tailY)
                close()
            }
            paint.color = dropColor
            canvas.drawPath(drop, paint)
            // Small satellite dots trailing the droplet, like the reference.
            for (i in 1..3) {
                val back = t - i * 0.07f
                if (back > 0f) {
                    val bx = startX + (targetX - startX) * back
                    val by = cy - 14f * density -
                        sin(back * Math.PI).toFloat() * 26f * density
                    paint.alpha = (170 - i * 45)
                    canvas.drawCircle(bx, by, (3.2f - i * 0.7f) * density, paint)
                }
            }
            paint.alpha = 255
        }

        // Active icon filled with the tab colour, with a small pop on landing.
        val pop = 1f + 0.22f * sin(min(1f, t) * Math.PI).toFloat() * (1f - t * 0.4f)
        val iconSize = 24f * density * pop
        val scale = iconSize / 24f
        canvas.save()
        canvas.translate(targetX - 12f * scale, cy - 12f * scale)
        canvas.scale(scale, scale)
        paint.color = color
        if (selected == 4) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.3f
            paint.strokeCap = Paint.Cap.ROUND
        } else {
            paint.style = Paint.Style.FILL
        }
        canvas.drawPath(iconPaths[selected], paint)
        canvas.restore()
        paint.style = Paint.Style.FILL
    }
}
