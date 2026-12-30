/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package dev.glassworks.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * The Glasshouse house, the mark the panel's screens use to tell their state: a rounded-square-free house outline
 * drawn in a 120-unit box. The top entry of [looks] sets its look: sky to violet, a dim or ghost outline, or rose and
 * dashed for a problem. [rising] runs the connecting animation, a slow pastel rainbow around the outline. Main thread.
 * (The class keeps the name and API of the old three-plate stack, so its callers did not change.)
 */
class StackView(context: Context) : View(context) {

    enum class Look {
        /** Not set yet: a faint dashed outline (setup's pending steps). */
        GHOST,
        /** Set: the sky-to-violet outline. */
        OUTLINE,
        /** A problem without a fault (Wi-Fi off): a dim outline. */
        DIM,
        /** Something is wrong here: a rose dashed outline. */
        PROBLEM,
        /** Lit: the outline at full brightness. */
        LIT,
    }

    /** The looks, top first; only the first one draws the house. */
    var looks: List<Look> = listOf(Look.LIT, Look.OUTLINE, Look.OUTLINE)
        set(v) { require(v.size == 3); field = v; invalidate() }

    /** Draw in a 120-unit box filling the view, instead of fitting the house to the view. */
    var viewBox = false
        set(v) { field = v; invalidate() }

    /** How far the house is lifted, in units (index 0; the others are kept for callers). */
    var lifts = floatArrayOf(0f, 0f, 0f)
        set(v) { field = v; invalidate() }

    /** The outline's brightness, 1 = full. */
    var glow = 1f
        set(v) { field = v; invalidate() }

    /** How much of [rising]'s colour shows, 0..1. */
    var risingMix = 1f
        set(v) { field = v; invalidate() }

    /** The slow rainbow (connecting): loops while the view is attached, and holds its first frame with animations off. */
    var rising = false
        set(v) { if (field != v) { field = v; if (v) startRising() else stopRising() } }

    private var phase = 0f
        set(v) { field = v; invalidate() }

    /** For the mock-ups: draw the rainbow at [phase] (0..1) without animating. */
    var held: Float? = null
        set(v) { field = v; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val house = Path()
    private val box = RectF()
    private var animator: ValueAnimator? = null

    /** Whether the rainbow is looping now (tests). */
    internal val looping: Boolean get() = animator?.isStarted == true

    private fun startRising() {
        if (animator != null || !isAttachedToWindow) return
        if (!Motion.animatorsOn(context)) { phase = 0f; return }
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = CYCLE_MS
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { phase = it.animatedValue as Float }
            start()
        }
    }

    private fun stopRising() {
        animator?.cancel()
        animator = null
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (rising) startRising()
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(c: Canvas) {
        val u = if (viewBox) width / 120f else min(width / CONTENT_W, height / CONTENT_H)
        if (u <= 0f) return
        val ox = if (viewBox) 0f else (width - CONTENT_W * u) / 2f - X0 * u
        val oy = if (viewBox) 0f else (height - CONTENT_H * u) / 2f - Y0 * u
        val lift = lifts[0]
        house.reset()
        house.moveTo(ox + 22f * u, oy + (103f - lift) * u)
        house.lineTo(ox + 22f * u, oy + (51f - lift) * u)
        house.lineTo(ox + 60f * u, oy + (17f - lift) * u)
        house.lineTo(ox + 98f * u, oy + (51f - lift) * u)
        house.lineTo(ox + 98f * u, oy + (103f - lift) * u)
        house.close()
        val level = glow.coerceIn(0f, 1f)
        val p = held ?: phase.takeIf { rising }
        when (val look = looks[0]) {
            Look.GHOST -> flat(c, Color.argb(56, 244, 244, 245), 4f * u, u, dashed = true)
            Look.PROBLEM -> flat(c, Glass.ROSE, 4.5f * u, u, dashed = true)
            Look.DIM -> flat(c, Color.argb(110, 244, 244, 245), 5f * u, u, dashed = false)
            Look.OUTLINE, Look.LIT -> gradient(c, u, level * (if (look == Look.LIT) 1f else 0.75f), if (p != null) p * 360f else null)
        }
    }

    private fun flat(c: Canvas, color: Int, width: Float, u: Float, dashed: Boolean) {
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeCap = Paint.Cap.ROUND
        paint.pathEffect = if (dashed) DashPathEffect(floatArrayOf(7f * u, 6f * u), 0f) else null
        paint.color = color
        c.drawPath(house, paint)
        paint.pathEffect = null
    }

    /** A soft glow, then the line: sky to violet, or a pastel rainbow at [hue] degrees while loading. */
    private fun gradient(c: Canvas, u: Float, level: Float, hue: Float?) {
        house.computeBounds(box, true)
        paint.style = Paint.Style.STROKE
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeCap = Paint.Cap.ROUND
        paint.pathEffect = null
        paint.shader = if (hue == null) LinearGradient(
            box.left, box.top, box.right, box.bottom,
            intArrayOf(Glass.SKY, Glass.INDIGO, Glass.VIOLET), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
        ) else LinearGradient(
            box.left, box.top, box.right, box.bottom,
            Color.HSVToColor(floatArrayOf(hue % 360f, 0.45f, 1f)),
            Color.HSVToColor(floatArrayOf((hue + 70f) % 360f, 0.45f, 1f)), Shader.TileMode.CLAMP,
        )
        paint.color = Color.WHITE
        paint.strokeWidth = 11f * u
        paint.alpha = (0.2f * level * 255).toInt()
        c.drawPath(house, paint)
        paint.strokeWidth = 5f * u
        paint.alpha = (0.92f * level * 255).toInt()
        c.drawPath(house, paint)
        paint.shader = null
        paint.alpha = 255
    }

    companion object {
        /** The house's extent in units (strokes included): x 18..102, y 12..108. */
        private const val X0 = 18f
        private const val Y0 = 12f
        private const val CONTENT_W = 84f
        private const val CONTENT_H = 96f
        /** One slow turn of the rainbow. */
        const val CYCLE_MS = 8000L

        /** How lit entry [i] (0 = top) is at [phase]: a pulse that starts at the bottom and rises. Kept for callers. */
        fun light(i: Int, phase: Float): Float {
            val x = phase * 1.6f - (2 - i) * 0.3f
            return if (x <= 0f || x >= 1f) 0f else sin(PI.toFloat() * x)
        }
    }
}