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

    /** Extracts a rich, low-luminance cinema ambient tint from a drama poster bitmap (<1ms, 12x12 grid). */
    fun extractAmbientColor(bitmap: android.graphics.Bitmap): Int {
        if (bitmap.isRecycled || bitmap.width < 4 || bitmap.height < 4) return backgroundTop
        var rSum = 0L; var gSum = 0L; var bSum = 0L; var count = 0L
        val stepX = (bitmap.width / 12).coerceAtLeast(1)
        val stepY = (bitmap.height / 12).coerceAtLeast(1)
        var y = stepY / 2
        while (y < bitmap.height) {
            var x = stepX / 2
            while (x < bitmap.width) {
                val px = bitmap.getPixel(x, y)
                val r = Color.red(px); val g = Color.green(px); val b = Color.blue(px)
                val maxC = maxOf(r, g, b); val minC = minOf(r, g, b)
                // Prefer colorful mid-tones, ignore pure black/white borders
                if (maxC in 36..240 && (maxC - minC) > 18) {
                    rSum += r; gSum += g; bSum += b; count++
                }
                x += stepX
            }
            y += stepY
        }
        if (count == 0L) return backgroundTop
        val hsv = FloatArray(3)
        Color.RGBToHSV((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt(), hsv)
        hsv[1] = hsv[1].coerceIn(0.28f, 0.56f)
        hsv[2] = hsv[2].coerceIn(0.18f, 0.27f)
        return Color.HSVToColor(hsv)
    }

    /** Smoothly crossfades a root container backdrop into the drama's poster ambient glow. */
    fun applyAmbientBackdrop(target: View, bitmap: android.graphics.Bitmap) {
        val tint = extractAmbientColor(bitmap)
        val next = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(tint, Color.rgb(12, 16, 25), background)
        )
        val current = target.background ?: backdrop()
        val td = android.graphics.drawable.TransitionDrawable(arrayOf(current, next)).apply {
            isCrossFadeEnabled = true
        }
        target.background = td
        td.startTransition(420)
    }

    /** Hardware-accelerated obsidian glass skeleton card with subtle breathing shimmer wave. */
    fun shimmerCard(context: Context, radiusDp: Int = 14, phaseOffsetMs: Long = 0L): View {
        val d = context.resources.displayMetrics.density
        val bg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(22, 29, 42), Color.rgb(32, 42, 60), Color.rgb(19, 26, 38))
        ).apply {
            cornerRadius = radiusDp * d
            setStroke((1f * d).toInt().coerceAtLeast(1), outline)
        }
        return View(context).apply {
            background = bg
            alpha = 0.55f
            android.animation.ObjectAnimator.ofFloat(this, View.ALPHA, 0.42f, 0.92f, 0.42f).apply {
                duration = 1350L
                startDelay = phaseOffsetMs
                repeatCount = android.animation.ValueAnimator.INFINITE
                interpolator = android.view.animation.AccelerateDecelerateInterpolator()
                start()
            }
        }
    }

    /** Multi-column poster skeleton grid matching TV Home / Rank / Search geometry. */
    fun shimmerGrid(context: Context, cols: Int = 5, rows: Int = 2, cardHeightDp: Int = 236): View {
        val d = context.resources.displayMetrics.density
        val gap = (16 * d).toInt()
        return android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            repeat(rows) { r ->
                val row = android.widget.LinearLayout(context).apply {
                    orientation = android.widget.LinearLayout.HORIZONTAL
                    setPadding(0, if (r == 0) (8 * d).toInt() else gap, 0, 0)
                }
                repeat(cols) { c ->
                    val cell = shimmerCard(context, 14, ((r * cols + c) * 90L) % 600L)
                    row.addView(cell, android.widget.LinearLayout.LayoutParams(0, (cardHeightDp * d).toInt(), 1f).apply {
                        if (c < cols - 1) rightMargin = gap
                    })
                }
                addView(row)
            }
        }
    }

    /** Sleek obsidian glass Hero Skeleton Card shown while Detail screen loads. */
    fun detailHeroSkeleton(context: Context): View {
        val d = context.resources.displayMetrics.density
        return android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding((28 * d).toInt(), (24 * d).toInt(), (28 * d).toInt(), (24 * d).toInt())
            background = glassPanel(context, 18)
            addView(shimmerCard(context, 12, 0L), android.widget.LinearLayout.LayoutParams((144 * d).toInt(), (204 * d).toInt()).apply {
                rightMargin = (24 * d).toInt()
            })
            val col = android.widget.LinearLayout(context).apply { orientation = android.widget.LinearLayout.VERTICAL }
            col.addView(shimmerCard(context, 8, 120L), android.widget.LinearLayout.LayoutParams((320 * d).toInt(), (30 * d).toInt()))
            col.addView(shimmerCard(context, 6, 220L), android.widget.LinearLayout.LayoutParams((210 * d).toInt(), (18 * d).toInt()).apply { topMargin = (14 * d).toInt() })
            col.addView(shimmerCard(context, 6, 320L), android.widget.LinearLayout.LayoutParams((460 * d).toInt(), (16 * d).toInt()).apply { topMargin = (18 * d).toInt() })
            col.addView(shimmerCard(context, 6, 380L), android.widget.LinearLayout.LayoutParams((380 * d).toInt(), (16 * d).toInt()).apply { topMargin = (10 * d).toInt() })
            col.addView(shimmerCard(context, 12, 460L), android.widget.LinearLayout.LayoutParams((172 * d).toInt(), (44 * d).toInt()).apply { topMargin = (24 * d).toInt() })
            addView(col, android.widget.LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    /** Formats a live episode-switch capsule label with a Coral-Gold glowing dot. */
    fun episodeCapsuleText(epNum: Int, total: Int): CharSequence {
        val raw = "●  第 $epNum 集  /  共 $total 集"
        return android.text.SpannableString(raw).apply {
            setSpan(
                android.text.style.ForegroundColorSpan(accent),
                0, 1,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    /** Formats a live tvOS floating glass OSD label with a Coral-Gold glowing dot. */
    fun osdCapsuleText(label: String): CharSequence {
        val raw = "●  $label"
        return android.text.SpannableString(raw).apply {
            setSpan(
                android.text.style.ForegroundColorSpan(accent),
                0, 1,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    /** Subtle Apple tvOS cascade entrance for first-screen catalog cards. */
    fun staggeredReveal(view: View, index: Int) {
        if (index !in 0..9) return
        val d = view.resources.displayMetrics.density
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = 10f * d
        view.animate()
            .alpha(1f).translationY(0f)
            .setStartDelay(index * 22L)
            .setDuration(220L)
            .setInterpolator(revealCurve)
            .start()
    }
}
