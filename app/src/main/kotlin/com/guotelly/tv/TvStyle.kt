// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.tv

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewOutlineProvider

/** BTelly-inspired living-room cinema visual system: obsidian canvas, glass cards, coral-gold focus ring. */
object TvStyle {
    val background = Color.rgb(9, 12, 18)
    val backgroundTop = Color.rgb(19, 27, 42)
    val surface = Color.rgb(20, 27, 38)
    val raised = Color.rgb(31, 42, 60)
    val raisedBottom = Color.rgb(22, 30, 44)
    val accent = Color.rgb(255, 107, 74)
    val accentSoft = Color.argb(46, 255, 107, 74)
    val online = Color.rgb(52, 211, 153)
    val text = Color.rgb(245, 247, 250)
    val muted = Color.rgb(148, 163, 184)
    val outline = Color.rgb(36, 47, 66)
    const val POSTER_ASPECT = .7f

    fun backdrop(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(backgroundTop, background, background)
    )

    fun glassPanel(context: Context, radius: Int = 16): GradientDrawable {
        val d = context.resources.displayMetrics.density
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.argb(246, 20, 27, 38), Color.argb(248, 12, 16, 24))
        ).apply {
            cornerRadius = radius * d
            setStroke((1.2f * d).toInt(), outline)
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
                cornerRadius = 12 * d
                setStroke((2.5f * d).toInt(), accent)
            }
        } else {
            GradientDrawable().apply {
                setColor(surface)
                cornerRadius = 12 * d
                setStroke((1f * d).toInt(), outline)
            }
        }
    }

    fun pill(context: Context, active: Boolean, focused: Boolean): GradientDrawable {
        val d = context.resources.displayMetrics.density
        return GradientDrawable().apply {
            cornerRadius = 20 * d
            when {
                focused -> {
                    setColor(Color.WHITE)
                    setStroke((2f * d).toInt(), accent)
                }
                active -> {
                    setColor(accentSoft)
                    setStroke((1.2f * d).toInt(), accent)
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
            1 -> Color.rgb(234, 179, 8)   // Gold
            2 -> Color.rgb(148, 163, 184) // Silver
            3 -> Color.rgb(194, 120, 74)  // Bronze
            else -> Color.argb(200, 15, 23, 42)
        }
        return GradientDrawable().apply {
            setColor(bg)
            cornerRadius = 8 * d
            if (rank > 3) setStroke((1f * d).toInt(), outline)
        }
    }

    fun clipRounded(view: View, radiusDp: Float = 10f) {
        val radiusPx = radiusDp * view.resources.displayMetrics.density
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                outline.setRoundRect(0, 0, v.width, v.height, radiusPx)
            }
        }
        view.clipToOutline = true
    }

    fun animateFocus(view: View, focused: Boolean, scale: Float = 1.045f) {
        val target = if (focused) scale else 1.0f
        view.animate().scaleX(target).scaleY(target).setDuration(120L).start()
        view.elevation = if (focused) 12f * view.resources.displayMetrics.density else 0f
    }
}
