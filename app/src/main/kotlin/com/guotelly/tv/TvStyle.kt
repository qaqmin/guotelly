// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.tv

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator

/** Apple tvOS & living-room cinema visual + motion system: specular dark glass, spring focus physics, fluid transitions. */
object TvStyle {
    val background = Color.rgb(9, 12, 18)
    val backgroundTop = Color.rgb(18, 25, 39)
    val surface = Color.rgb(18, 24, 34)
    val raised = Color.rgb(32, 43, 62)
    val raisedBottom = Color.rgb(21, 29, 43)
    val accent = Color.rgb(255, 107, 74)
    val accentSoft = Color.argb(46, 255, 107, 74)
    val online = Color.rgb(52, 211, 153)
    val text = Color.rgb(245, 247, 250)
    val muted = Color.rgb(148, 163, 184)
    val outline = Color.argb(30, 255, 255, 255) // Whisper-thin specular hairline
    const val POSTER_ASPECT = .7f

    private val focusInCurve = OvershootInterpolator(1.45f)
    private val focusOutCurve = DecelerateInterpolator(2.0f)
    private val revealCurve = DecelerateInterpolator(2.2f)

    fun backdrop(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(backgroundTop, background, background)
    )

    fun glassPanel(context: Context, radius: Int = 18): GradientDrawable {
        val d = context.resources.displayMetrics.density
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.argb(244, 24, 32, 46), Color.argb(248, 13, 17, 26))
        ).apply {
            cornerRadius = radius * d
            setStroke((1.1f * d).toInt().coerceAtLeast(1), outline)
        }
    }

    fun shape(context: Context, color: Int, border: Int = Color.TRANSPARENT, radius: Int = 12): GradientDrawable {
        val d = context.resources.displayMetrics.density
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius * d
            setStroke((if (border == Color.TRANSPARENT) 0f else 2.2f * d).toInt(), border)
        }
    }

    fun card(context: Context, focused: Boolean): GradientDrawable {
        val d = context.resources.displayMetrics.density
        return if (focused) {
            GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(raised, raisedBottom)).apply {
                cornerRadius = 14 * d
                setStroke((2.5f * d).toInt(), accent)
            }
        } else {
            GradientDrawable().apply {
                setColor(surface)
                cornerRadius = 14 * d
                setStroke((1f * d).toInt().coerceAtLeast(1), outline)
            }
        }
    }

    fun pill(context: Context, active: Boolean, focused: Boolean): GradientDrawable {
        val d = context.resources.displayMetrics.density
        return GradientDrawable().apply {
            cornerRadius = 22 * d
            when {
                focused -> {
                    setColor(Color.WHITE)
                    setStroke((2f * d).toInt(), accent)
                }
                active -> {
                    setColor(accentSoft)
                    setStroke((1.2f * d).toInt().coerceAtLeast(1), accent)
                }
                else -> {
                    setColor(Color.TRANSPARENT)
                    setStroke(0, Color.TRANSPARENT)
                }
            }
        }
    }

    fun rankBadge(context: Context, rank: Int): GradientDrawable {
        val d = context.resources.displayMetrics.density
        val bg = when (rank) {
            1 -> Color.rgb(234, 179, 8)
            2 -> Color.rgb(203, 213, 225)
            3 -> Color.rgb(205, 127, 75)
            else -> Color.argb(208, 12, 17, 28)
        }
        return GradientDrawable().apply {
            setColor(bg)
            cornerRadius = 8 * d
            if (rank > 3) setStroke((1f * d).toInt().coerceAtLeast(1), outline)
        }
    }

    fun clipRounded(view: View, radiusDp: Float = 11f) {
        val radiusPx = radiusDp * view.resources.displayMetrics.density
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                outline.setRoundRect(0, 0, v.width, v.height, radiusPx)
            }
        }
        view.clipToOutline = true
    }

    /** Dual-curve tvOS spring focus animation with subtle upward lift & elevation shadow. */
    fun animateFocus(view: View, focused: Boolean, scale: Float = 1.052f) {
        val d = view.resources.displayMetrics.density
        view.animate().cancel()
        if (focused) {
            view.animate()
                .scaleX(scale).scaleY(scale)
                .translationY(-2f * d)
                .setDuration(235L)
                .setInterpolator(focusInCurve)
                .start()
            view.elevation = 16f * d
        } else {
            view.animate()
                .scaleX(1.0f).scaleY(1.0f)
                .translationY(0f)
                .setDuration(175L)
                .setInterpolator(focusOutCurve)
                .start()
            view.elevation = 0f
        }
    }

    /** Subtle Apple-style entrance fade + gentle rise for hero cards, panels, and screen switches. */
    fun reveal(view: View, slideDp: Float = 12f, duration: Long = 250L) {
        val d = view.resources.displayMetrics.density
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = slideDp * d
        view.animate()
            .alpha(1f).translationY(0f)
            .setDuration(duration)
            .setInterpolator(revealCurve)
            .start()
    }

    /** Smooth crossfade when async artwork arrives from disk/network. */
    fun crossfade(view: View, duration: Long = 240L) {
        view.animate().cancel()
        view.alpha = 0f
        view.animate().alpha(1f).setDuration(duration).setInterpolator(focusOutCurve).start()
    }
}
