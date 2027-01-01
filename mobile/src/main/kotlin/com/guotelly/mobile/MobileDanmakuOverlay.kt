// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.mobile

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import android.view.View
import com.hongguotv.core.DanmakuPrefs

/**
 * Lightweight Canvas scrolling danmaku overlay for Mobile & Tablet playback.
 * Uses the actual View bounds (not full display width) so dual-pane tablet
 * playback clips and paces danmaku cleanly inside the video viewport.
 */
class MobileDanmakuOverlay(context: Context) : View(context) {

    data class Params(
        val sizeIndex: Int = 1,
        val rowsIndex: Int = 1,
        val alphaIndex: Int = 1,
        val travelSec: Float = 9.5f,
    )

    private data class Style(
        val textSizePx: Float,
        val speedPxPerSec: Float,
        val lineHeightPx: Float,
        val maxRows: Int,
        val topMarginPx: Float,
        val alpha: Int,
    )

    private class Shot(
        val text: String,
        val textWidth: Float,
        var x: Float,
        val row: Int,
        val startAtMs: Long,
    )

    private data class Pending(val timeMs: Long, val text: String)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.8f
        color = Color.argb(170, 0, 0, 0)
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private var params = Params()
    private var style = computeStyle(context.resources.displayMetrics.widthPixels, context.resources.displayMetrics.heightPixels)

    private val shots = mutableListOf<Shot>()
    private val pending = mutableListOf<Pending>()
    private val pool = mutableListOf<String>()
    private var loopIndex = 0
    private var nextLoopEmitMs = 0L
    private var running = false
    private var lastFrameMs = 0L
    private var playheadMs = 0L
    private var playheadRate = 1f
    private var playheadMoving = false
    private var playheadAnchorRealtime = 0L
    private var playheadAnchorMs = 0L

    private fun computeStyle(viewW: Int, viewH: Int): Style {
        val density = resources.displayMetrics.density
        val w = viewW.coerceAtLeast((300f * density).toInt())
        val h = viewH.coerceAtLeast((300f * density).toInt())
        val sizeSp = when (params.sizeIndex.coerceIn(0, 2)) {
            0 -> 13f
            2 -> 18f
            else -> 15.5f
        }
        val rows = when (params.rowsIndex.coerceIn(0, 2)) {
            0 -> 2
            2 -> 5
            else -> 3
        }
        val alphaIdx = params.alphaIndex.coerceIn(0, DanmakuPrefs.alphas.lastIndex)
        val lineHeight = sizeSp * density * 1.95f
        return Style(
            textSizePx = sizeSp * density,
            speedPxPerSec = (w + 260f * density) / params.travelSec,
            lineHeightPx = lineHeight,
            maxRows = rows,
            topMarginPx = (h * 0.08f).coerceIn(density * 36f, density * 72f),
            alpha = DanmakuPrefs.alphas[alphaIdx],
        )
    }

    fun restyle(next: Params) {
        params = next
        style = computeStyle(if (width > 0) width else resources.displayMetrics.widthPixels, if (height > 0) height else resources.displayMetrics.heightPixels)
        invalidate()
    }

    fun append(items: List<Pair<Long, String>>) {
        if (items.isEmpty()) return
        items.forEach { pool.add(it.second) }
        pending.addAll(items.map { Pending(it.first, it.second) })
        pending.sortBy { it.timeMs }
        ensureRunning()
    }

    fun update(positionMs: Long, rate: Float, playing: Boolean) {
        playheadRate = rate
        playheadMoving = playing
        playheadAnchorRealtime = SystemClock.elapsedRealtime()
        playheadAnchorMs = positionMs
        if (positionMs + 1500L < playheadMs) {
            shots.clear()
            nextLoopEmitMs = 0L
        }
        playheadMs = positionMs
        if (playing && (pending.isNotEmpty() || pool.isNotEmpty())) ensureRunning()
    }

    fun shutdown() {
        running = false
        pending.clear()
        shots.clear()
        pool.clear()
        loopIndex = 0
        nextLoopEmitMs = 0L
        playheadMs = 0L
        playheadMoving = false
        playheadRate = 1f
        playheadAnchorMs = 0L
        playheadAnchorRealtime = SystemClock.elapsedRealtime()
        invalidate()
    }

    private fun ensureRunning() {
        if (running) return
        running = true
        lastFrameMs = SystemClock.elapsedRealtime()
        postInvalidateOnAnimation()
    }

    private fun currentPlayhead(): Long {
        if (!playheadMoving) return playheadMs
        val elapsed = SystemClock.elapsedRealtime() - playheadAnchorRealtime
        return playheadAnchorMs + (elapsed * playheadRate).toLong()
    }

    private fun rowOccupied(row: Int, nowMs: Long): Boolean =
        shots.any { s ->
            s.row == row && (nowMs - s.startAtMs) * style.speedPxPerSec / 1000f < s.textWidth + style.lineHeightPx * 0.7f
        }

    override fun onDraw(canvas: Canvas) {
        if (!running) return
        val nowMs = SystemClock.elapsedRealtime()
        val dt = (nowMs - lastFrameMs).coerceIn(0L, 120L)
        lastFrameMs = nowMs
        val vw = width.toFloat()
        if (vw <= 0f) return

        paint.textSize = style.textSizePx
        strokePaint.textSize = style.textSizePx

        if (playheadMoving) {
            val dx = style.speedPxPerSec * dt / 1000f
            shots.removeAll { s -> s.x + s.textWidth < -style.lineHeightPx }
            shots.forEach { it.x -= dx }

            val head = currentPlayhead()
            while (pending.isNotEmpty() && pending.first().timeMs <= head) {
                val item = pending.removeAt(0)
                if (head - item.timeMs <= 5_000L) {
                    emitShot(item.text, nowMs, vw)
                }
            }

            if (pool.isNotEmpty()) {
                val nextRealMs = pending.firstOrNull()?.timeMs ?: Long.MAX_VALUE
                if (head + 8_000L < nextRealMs) {
                    if (nextLoopEmitMs <= 0L) nextLoopEmitMs = head
                    if (head >= nextLoopEmitMs) {
                        emitShot(pool[loopIndex % pool.size], nowMs, vw)
                        loopIndex++
                        nextLoopEmitMs = head + (60_000L / pool.size).coerceIn(2_500L, 6_500L)
                    }
                }
            }
        }

        if (shots.isEmpty() && pending.isEmpty() && (pool.isEmpty() || !playheadMoving)) {
            running = false
            return
        }

        paint.color = Color.argb(style.alpha, 255, 255, 255)
        for (s in shots) {
            val y = style.topMarginPx + (s.row + 1) * style.lineHeightPx - style.lineHeightPx * 0.32f
            canvas.drawText(s.text, s.x, y, strokePaint)
            canvas.drawText(s.text, s.x, y, paint)
        }
        if (playheadMoving || shots.isNotEmpty()) {
            postInvalidateOnAnimation()
        } else {
            running = false
        }
    }

    private fun emitShot(text: String, nowMs: Long, vw: Float) {
        val tw = paint.measureText(text)
        var row = -1
        for (r in 0 until style.maxRows) {
            if (!rowOccupied(r, nowMs)) {
                row = r
                break
            }
        }
        if (row >= 0) shots.add(Shot(text, tw, vw, row, nowMs))
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        running = false
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            style = computeStyle(w, h)
        }
    }
}
