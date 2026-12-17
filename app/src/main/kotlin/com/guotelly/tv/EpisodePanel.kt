// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.tv

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.*

/** Floating obsidian-glass remote side panel for fast episode selection. */
class EpisodePanel(
    private val activity: Activity, private val count: Int, private val current: Int,
    private val locate: (Int, View, (Int) -> Unit) -> Unit,
    private val select: (Int) -> Unit, private val closed: () -> Unit
) {
    private val dialog = Dialog(activity)
    private var group = current / 20
    private var focused = current
    private fun dp(n: Int) = (n * activity.resources.displayMetrics.density).toInt()
    private fun label(value: String, size: Float = 17f, color: Int = TvStyle.text) = TextView(activity).apply {
        text = value; textSize = size; setTextColor(color); setPadding(dp(8), dp(6), dp(8), dp(6))
    }
    private fun button(value: String, active: Boolean = false, action: () -> Unit) = label(value, 16f).apply {
        id = View.generateViewId(); gravity = Gravity.CENTER; minHeight = dp(46)
        isFocusable = true; isFocusableInTouchMode = true
        setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
        fun paint(focus: Boolean) {
            setTextColor(if (focus) Color.WHITE else if (active) TvStyle.accent else TvStyle.text)
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                when {
                    focus -> {
                        setColor(TvStyle.accent)
                        setStroke(dp(2), Color.WHITE)
                    }
                    active -> {
                        setColor(TvStyle.accentSoft)
                        setStroke(dp(1), TvStyle.accent)
                    }
                    else -> {
                        setColor(TvStyle.surface)
                        setStroke(dp(1), TvStyle.outline)
                    }
                }
            }
            TvStyle.animateFocus(this, focus, 1.04f)
        }
        paint(false)
        setOnFocusChangeListener { _, hasFocus -> paint(hasFocus) }
        setOnClickListener { action() }
    }

    fun show() {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setOnDismissListener { closed() }
        render(); dialog.show()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setGravity(Gravity.END or Gravity.CENTER_VERTICAL)
            attributes = attributes.apply { x = (activity.resources.displayMetrics.widthPixels * .035f).toInt() }
            setLayout(
                minOf(dp(540), (activity.resources.displayMetrics.widthPixels * .8f).toInt()),
                (activity.resources.displayMetrics.heightPixels * .9f).toInt()
            )
        }
    }

    fun dismiss() = dialog.dismiss()

    private fun render() {
        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = TvStyle.glassPanel(activity, 18)
            clipChildren = false; clipToPadding = false
        }
        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(8))
        }
        header.addView(View(activity).apply { background = TvStyle.shape(activity, TvStyle.accent, radius = 2) }, LinearLayout.LayoutParams(dp(4), dp(20)).apply { rightMargin = dp(10) })
        header.addView(label("选集  ·  正在播放第 ${current + 1} 集", 19f).apply { setTypeface(null, Typeface.BOLD); setPadding(0, 0, 0, 0) })
        content.addView(header)

        val actions = LinearLayout(activity).apply { clipChildren = false; clipToPadding = false }
        val close = button("关闭") { dismiss() }
        lateinit var jump: TextView
        jump = button("跳转集数") { locate(focused, jump) { target -> focused = target; group = target / 20; render() } }
        listOf(close, jump).forEach { actions.addView(it, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }) }
        content.addView(actions)

        val paging = LinearLayout(activity).apply { clipChildren = false; clipToPadding = false }
        val previous = button("‹ 上一组") { group--; focused = group * 20; render() }.apply { isEnabled = group > 0; isFocusable = isEnabled; alpha = if (isEnabled) 1f else .35f }
        val next = button("下一组 ›") { group++; focused = group * 20; render() }.apply { isEnabled = (group + 1) * 20 < count; isFocusable = isEnabled; alpha = if (isEnabled) 1f else .35f }
        listOf(previous, next).forEach { paging.addView(it, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }) }
        content.addView(paging)

        content.addView(label("第 ${group * 20 + 1}—${minOf((group + 1) * 20, count)} 集 / 共 $count 集", 13f, TvStyle.muted).apply { setPadding(dp(4), dp(8), dp(4), dp(6)) })

        val scroll = ScrollView(activity).apply { isVerticalScrollBarEnabled = false; clipChildren = false; clipToPadding = false }
        val grid = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false; setPadding(dp(2), dp(4), dp(2), dp(8)) }
        scroll.addView(grid)
        content.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val cells = mutableListOf<TextView>()
        (group * 20 until minOf((group + 1) * 20, count)).toList().chunked(5).forEach { indexes ->
            val row = LinearLayout(activity).apply { clipChildren = false; clipToPadding = false }
            indexes.forEach { index ->
                val cell = button("${index + 1}", index == current) { select(index) }
                cell.contentDescription = "第 ${index + 1} 集" + (if (index == current) "，当前播放" else "")
                row.addView(cell, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
                cells += cell
            }
            repeat(5 - indexes.size) { row.addView(Space(activity), LinearLayout.LayoutParams(0, 1, 1f)) }
            grid.addView(row)
        }
        cells.forEachIndexed { i, cell ->
            cell.nextFocusLeftId = cells[if (i % 5 == 0) i else i - 1].id
            cell.nextFocusRightId = cells[if (i % 5 == 4 || i == cells.lastIndex) i else i + 1].id
            cell.nextFocusUpId = if (i >= 5) cells[i - 5].id else if (i < 3 && previous.isFocusable) previous.id else if (next.isFocusable) next.id else jump.id
            cell.nextFocusDownId = cells[if (i + 5 < cells.size) i + 5 else if (i / 5 < cells.lastIndex / 5) cells.lastIndex else i].id
        }
        previous.nextFocusUpId = close.id; next.nextFocusUpId = jump.id
        previous.nextFocusDownId = cells.first().id; next.nextFocusDownId = cells[minOf(4, cells.lastIndex)].id
        close.nextFocusDownId = if (previous.isFocusable) previous.id else cells.first().id
        jump.nextFocusDownId = if (next.isFocusable) next.id else cells[minOf(4, cells.lastIndex)].id
        close.nextFocusLeftId = close.id; close.nextFocusRightId = jump.id; jump.nextFocusLeftId = close.id; jump.nextFocusRightId = jump.id
        dialog.setContentView(content)
        content.alpha = 0f; content.translationX = dp(42).toFloat()
        content.animate().alpha(1f).translationX(0f).setDuration(240L).setInterpolator(android.view.animation.DecelerateInterpolator(2.4f)).start()
        cells[(focused - group * 20).coerceIn(0, cells.lastIndex)].requestFocus()
    }
}
