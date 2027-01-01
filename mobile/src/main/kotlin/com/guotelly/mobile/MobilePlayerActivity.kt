// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.mobile

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.util.Rational
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.*
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import com.hongguotv.core.ContentRepository
import com.hongguotv.core.ContentType
import com.hongguotv.core.DanmakuItem
import com.hongguotv.core.Detail
import com.hongguotv.core.RemoteVideo
import com.hongguotv.core.Series
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.Executors
import kotlin.math.abs

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class MobilePlayerActivity : Activity() {
    companion object {
        private const val ACCENT = 0xFFFF6B4A.toInt()
        private const val ACCENT_SOFT = 0x2EFF6B4A
        private const val OUTLINE = 0x1FFFFFFF
        private const val TEXT = 0xFFF5F7FA.toInt()
        private const val MUTED = 0xFF94A3B8.toInt()
        private const val SIDEBAR_BG = 0xFF0E1420.toInt()
        private const val GLASS_TOP = 0xF418202E.toInt()
        private const val GLASS_BOT = 0xF80D111A.toInt()
    }

    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newFixedThreadPool(3)
    private val repository = ContentRepository()
    private lateinit var store: MobileStore
    private lateinit var account: MobileAccountManager

    private lateinit var series: Series
    private var detail: Detail? = null
    private var episodeIndex = 0
    private var player: ExoPlayer? = null
    private var activeVideo: RemoteVideo? = null
    private var playGeneration = 0
    private var hudVisible = true
    private var longPressBoosting = false
    private var screenLocked = false
    private var sidebarCollapsed = false
    private var sidebarTab = 0 // 0=选集 1=弹幕/热评 2=简介
    private var qualityLabel = ""
    private var inPipMode = false
    private var episodeComments: List<DanmakuItem> = emptyList()
    private var danmakuLoading = false

    private lateinit var videoContainer: FrameLayout
    private lateinit var sidebarDivider: View
    private lateinit var sidebarContainer: LinearLayout
    private lateinit var sidebarContentHost: FrameLayout
    private val sidebarTabBtns = ArrayList<TextView>()
    private lateinit var sidebarToggleBtn: TextView

    private lateinit var playerView: PlayerView
    private lateinit var danmakuOverlay: MobileDanmakuOverlay
    private lateinit var hudOverlay: RelativeLayout
    private lateinit var topBar: LinearLayout
    private lateinit var bottomBar: LinearLayout
    private lateinit var titleTv: TextView
    private lateinit var statusTv: TextView
    private lateinit var boostBadge: TextView
    private lateinit var epCapsule: TextView
    private lateinit var centerPulse: TextView
    private lateinit var seekPreview: TextView
    private lateinit var unlockPill: TextView
    private var hSeeking = false
    private var hStartX = 0f
    private var hStartY = 0f
    private var hBasePosMs = 0L
    private var hTargetPosMs = 0L
    private var vEdgeMode = 0 // 0=none, 1=brightness (left 20%), 2=volume (right 20%)
    private var vBaseVal = 0f
    private lateinit var favBtn: TextView
    private lateinit var lockBtn: TextView
    private lateinit var danmakuBtn: TextView
    private lateinit var speedBtn: TextView
    private lateinit var playPauseBtn: TextView
    private lateinit var timeTv: TextView
    private lateinit var seekBar: SeekBar
    private var userSeeking = false

    private val hideHudRunnable = Runnable {
        if (hudVisible && player?.isPlaying == true && !userSeeking) setHudVisible(false)
    }

    private val hideUnlockPillRunnable = Runnable {
        if (unlockPill.visibility == View.VISIBLE) {
            unlockPill.animate().alpha(0f).setDuration(200L)
                .withEndAction { unlockPill.visibility = View.GONE; unlockPill.alpha = 1f }.start()
        }
    }

    private val hideEpCapsuleRunnable = Runnable {
        if (epCapsule.visibility == View.VISIBLE) {
            epCapsule.animate().cancel()
            epCapsule.animate().alpha(0f).translationY(-dp(8).toFloat()).setDuration(220L)
                .setInterpolator(DecelerateInterpolator(2.0f))
                .withEndAction { epCapsule.visibility = View.GONE; epCapsule.alpha = 1f; epCapsule.translationY = 0f }
                .start()
        }
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            val p = player
            if (p != null) {
                val dur = p.duration.coerceAtLeast(0L)
                val pos = p.currentPosition.coerceAtLeast(0L)
                if (!userSeeking && dur > 0) {
                    seekBar.max = dur.toInt()
                    seekBar.progress = pos.toInt()
                    timeTv.text = "${fmt(pos)} / ${fmt(dur)}"
                }
                if (store.danmakuEnabled && !inPipMode) {
                    danmakuOverlay.update(pos, store.playbackSpeed, p.isPlaying)
                }
            }
            main.postDelayed(this, 400)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun screenWidthDp(): Int = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
    private fun screenHeightDp(): Int = (resources.displayMetrics.heightPixels / resources.displayMetrics.density).toInt()
    private fun smallestWidthDp(): Int = resources.configuration.smallestScreenWidthDp
    private fun isDualPaneEligible(): Boolean =
        TabletLayoutSpec.useDualPanePlayer(screenWidthDp(), screenHeightDp(), smallestWidthDp())

    private fun glassPill(radiusDp: Int = 20, fill: Int = GLASS_TOP, stroke: Int = OUTLINE): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(fill, GLASS_BOT)).apply {
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(dp(1).coerceAtLeast(1), stroke)
        }

    private fun attachPressPhysics(v: View) {
        v.setOnTouchListener { view, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> view.animate().scaleX(0.93f).scaleY(0.93f).setDuration(90L).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> view.animate().scaleX(1f).scaleY(1f)
                    .setDuration(200L).setInterpolator(OvershootInterpolator(1.6f)).start()
            }
            false
        }
    }

    private fun currentDanmakuParams(): MobileDanmakuOverlay.Params = MobileDanmakuOverlay.Params(
        sizeIndex = store.danmakuSizeIndex,
        rowsIndex = store.danmakuRowsIndex,
        alphaIndex = store.danmakuAlphaIndex
    )

    private fun showPlayerOsd(label: String, durationMs: Long = 1800L) {
        if (inPipMode) return
        main.removeCallbacks(hideEpCapsuleRunnable)
        val raw = "●  $label"
        epCapsule.text = SpannableString(raw).apply {
            setSpan(ForegroundColorSpan(ACCENT), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        epCapsule.animate().cancel()
        epCapsule.visibility = View.VISIBLE
        epCapsule.alpha = 0f
        epCapsule.translationY = -dp(10).toFloat()
        epCapsule.animate().alpha(1f).translationY(0f).setDuration(200L)
            .setInterpolator(DecelerateInterpolator(2.2f)).start()
        main.postDelayed(hideEpCapsuleRunnable, durationMs)
    }

    private fun showEpisodeCapsule(epNum: Int, total: Int) = showPlayerOsd("第 $epNum 集  /  共 $total 集", 1800L)

    private fun pulseCenter(symbol: String) {
        if (inPipMode) return
        centerPulse.animate().cancel()
        centerPulse.text = symbol
        centerPulse.visibility = View.VISIBLE
        centerPulse.alpha = 0.95f
        centerPulse.scaleX = 0.72f
        centerPulse.scaleY = 0.72f
        centerPulse.animate().scaleX(1.06f).scaleY(1.06f).setDuration(180L)
            .setInterpolator(OvershootInterpolator(1.7f))
            .withEndAction {
                centerPulse.animate().alpha(0f).scaleX(1.18f).scaleY(1.18f).setDuration(280L)
                    .withEndAction { centerPulse.visibility = View.GONE }.start()
            }.start()
    }

    private fun scheduleHudAutoHide() {
        main.removeCallbacks(hideHudRunnable)
        if (hudVisible && player?.isPlaying == true) {
            main.postDelayed(hideHudRunnable, 3800L)
        }
    }

    private fun setHudVisible(show: Boolean) {
        hudVisible = show && !inPipMode && !screenLocked
        main.removeCallbacks(hideHudRunnable)
        topBar.animate().cancel()
        bottomBar.animate().cancel()
        if (hudVisible) {
            hudOverlay.visibility = View.VISIBLE
            topBar.alpha = 0f; topBar.translationY = -dp(14).toFloat()
            bottomBar.alpha = 0f; bottomBar.translationY = dp(18).toFloat()
            topBar.animate().alpha(1f).translationY(0f).setDuration(200L)
                .setInterpolator(DecelerateInterpolator(2.2f)).start()
            bottomBar.animate().alpha(1f).translationY(0f).setDuration(220L)
                .setInterpolator(DecelerateInterpolator(2.2f)).start()
            scheduleHudAutoHide()
        } else {
            topBar.animate().alpha(0f).translationY(-dp(12).toFloat()).setDuration(180L)
                .setInterpolator(DecelerateInterpolator(2.0f)).start()
            bottomBar.animate().alpha(0f).translationY(dp(14).toFloat()).setDuration(180L)
                .setInterpolator(DecelerateInterpolator(2.0f))
                .withEndAction { if (!hudVisible) hudOverlay.visibility = View.GONE }.start()
        }
    }

    private fun flashUnlockPill() {
        main.removeCallbacks(hideUnlockPillRunnable)
        unlockPill.animate().cancel()
        unlockPill.visibility = View.VISIBLE
        unlockPill.alpha = 1f
        main.postDelayed(hideUnlockPillRunnable, 2600L)
    }

    private fun toggleScreenLock() {
        screenLocked = !screenLocked
        if (screenLocked) {
            setHudVisible(false)
            lockBtn.text = "🔒"
            flashUnlockPill()
            showPlayerOsd("已锁屏防误触 · 点击屏幕解锁")
        } else {
            main.removeCallbacks(hideUnlockPillRunnable)
            unlockPill.visibility = View.GONE
            lockBtn.text = "🔓"
            setHudVisible(true)
            showPlayerOsd("已解除锁屏")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        store = MobileStore(this)
        account = MobileAccountManager(repository.http, store)

        series = Series(
            id = intent.getStringExtra("id") ?: "",
            title = intent.getStringExtra("title") ?: "短剧播放",
            cover = intent.getStringExtra("cover") ?: "",
            description = intent.getStringExtra("description") ?: "",
            badge = intent.getStringExtra("badge") ?: "",
            tags = intent.getStringExtra("tags") ?: ""
        )
        if (series.id.isBlank()) { finish(); return }

        buildUi()
        applyResponsivePlayerLayout()
        main.post(tickRunnable)
        loadDetailAndPlay()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyResponsivePlayerLayout()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipMode = isInPictureInPictureMode
        if (inPipMode) {
            hudOverlay.visibility = View.GONE
            danmakuOverlay.visibility = View.GONE
            epCapsule.visibility = View.GONE
            boostBadge.visibility = View.GONE
            unlockPill.visibility = View.GONE
        } else {
            danmakuOverlay.visibility = if (store.danmakuEnabled) View.VISIBLE else View.GONE
            setHudVisible(true)
        }
        applyResponsivePlayerLayout()
    }

    private fun applyResponsivePlayerLayout() {
        val showSidebar = isDualPaneEligible() && !sidebarCollapsed && !inPipMode
        sidebarContainer.visibility = if (showSidebar) View.VISIBLE else View.GONE
        sidebarDivider.visibility = if (showSidebar) View.VISIBLE else View.GONE
        if (showSidebar) {
            val sideW = dp(TabletLayoutSpec.playerSidebarWidthDp(screenWidthDp()))
            sidebarContainer.layoutParams = LinearLayout.LayoutParams(sideW, ViewGroup.LayoutParams.MATCH_PARENT)
            renderSidebarContent()
        }
        sidebarToggleBtn.visibility = if (isDualPaneEligible() && !inPipMode) View.VISIBLE else View.GONE
        sidebarToggleBtn.text = if (sidebarCollapsed) "展开侧栏" else "收起侧栏"
    }

    private fun buildUi() {
        val outerRoot = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.BLACK)
        }

        videoContainer = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF0E1422.toInt(), Color.BLACK, 0xFF090D16.toInt())
            )
        }
        playerView = PlayerView(this).apply {
            useController = false
            setBackgroundColor(Color.TRANSPARENT)
        }
        videoContainer.addView(playerView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Canvas scrolling danmaku overlay clipped to videoContainer
        danmakuOverlay = MobileDanmakuOverlay(this).apply {
            restyle(currentDanmakuParams())
            visibility = if (store.danmakuEnabled) View.VISIBLE else View.GONE
        }
        videoContainer.addView(danmakuOverlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val gd = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (screenLocked) {
                    flashUnlockPill()
                    return true
                }
                setHudVisible(!hudVisible)
                return true
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (screenLocked) {
                    flashUnlockPill()
                    return true
                }
                val p = player ?: return false
                if (p.isPlaying) { p.pause(); pulseCenter("⏸") } else { p.play(); pulseCenter("▶") }
                return true
            }
            override fun onLongPress(e: MotionEvent) {
                if (screenLocked) return
                val p = player ?: return
                longPressBoosting = true
                p.setPlaybackSpeed(2.0f)
                boostBadge.animate().cancel()
                boostBadge.visibility = View.VISIBLE
                boostBadge.alpha = 0f; boostBadge.scaleX = 0.9f; boostBadge.scaleY = 0.9f
                boostBadge.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180L)
                    .setInterpolator(OvershootInterpolator(1.5f)).start()
            }
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (screenLocked || e1 == null) return false
                val dy = e2.y - e1.y
                val dx = e2.x - e1.x
                if (abs(dy) > dp(60) && abs(dy) > abs(dx) * 1.4f) {
                    if (dy < 0) switchEpisode(episodeIndex + 1) else switchEpisode(episodeIndex - 1)
                    return true
                }
                return false
            }
        })
        playerView.setOnTouchListener { view, ev ->
            if (screenLocked) {
                gd.onTouchEvent(ev)
                return@setOnTouchListener true
            }
            val vw = view.width.coerceAtLeast(1)
            val vh = view.height.coerceAtLeast(1)
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    hStartX = ev.x; hStartY = ev.y; hSeeking = false; vEdgeMode = 0
                    hBasePosMs = player?.currentPosition?.coerceAtLeast(0L) ?: 0L
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!longPressBoosting) {
                        val dx = ev.x - hStartX
                        val dy = ev.y - hStartY
                        val dur = player?.duration ?: 0L
                        if (!hSeeking && dur > 0L && abs(dx) > dp(24) && abs(dx) > abs(dy) * 1.5f) {
                            hSeeking = true
                            seekPreview.animate().cancel()
                            seekPreview.visibility = View.VISIBLE
                            seekPreview.alpha = 1f
                        }
                        if (hSeeking && dur > 0L) {
                            val deltaMs = ((dx / vw) * 90_000f).toLong()
                            hTargetPosMs = (hBasePosMs + deltaMs).coerceIn(0L, dur)
                            val actualDeltaSec = (hTargetPosMs - hBasePosMs) / 1000L
                            val sign = if (actualDeltaSec >= 0) "+" else ""
                            val arrow = if (actualDeltaSec >= 0) "⏩" else "⏪"
                            seekPreview.text = "$arrow  ${fmt(hTargetPosMs)} / ${fmt(dur)}  (${sign}${actualDeltaSec}s)"
                            return@setOnTouchListener true
                        }

                        if (!hSeeking && vEdgeMode == 0 && abs(dy) > dp(24) && abs(dy) > abs(dx) * 1.5f) {
                            if (hStartX < vw * 0.22f) {
                                vEdgeMode = 1
                                val cur = window.attributes.screenBrightness
                                vBaseVal = if (cur < 0f) 0.5f else cur
                                seekPreview.animate().cancel(); seekPreview.visibility = View.VISIBLE; seekPreview.alpha = 1f
                            } else if (hStartX > vw * 0.78f) {
                                vEdgeMode = 2
                                val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
                                val maxV = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                vBaseVal = am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat() / maxV
                                seekPreview.animate().cancel(); seekPreview.visibility = View.VISIBLE; seekPreview.alpha = 1f
                            }
                        }
                        if (vEdgeMode == 1) {
                            val nextB = (vBaseVal - dy / (vh * 0.55f)).coerceIn(0.05f, 1.0f)
                            val lp = window.attributes
                            lp.screenBrightness = nextB
                            window.attributes = lp
                            seekPreview.text = "☀  亮度 ${(nextB * 100).toInt()}%"
                            return@setOnTouchListener true
                        } else if (vEdgeMode == 2) {
                            val nextV = (vBaseVal - dy / (vh * 0.55f)).coerceIn(0f, 1.0f)
                            val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
                            val maxV = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (nextV * maxV).toInt(), 0)
                            seekPreview.text = "🔊  音量 ${(nextV * 100).toInt()}%"
                            return@setOnTouchListener true
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (vEdgeMode != 0) {
                        vEdgeMode = 0
                        seekPreview.animate().alpha(0f).setDuration(180L)
                            .withEndAction { seekPreview.visibility = View.GONE; seekPreview.alpha = 1f }.start()
                        return@setOnTouchListener true
                    }
                    if (hSeeking) {
                        hSeeking = false
                        if (ev.action == MotionEvent.ACTION_UP) {
                            player?.seekTo(hTargetPosMs)
                        }
                        seekPreview.animate().alpha(0f).setDuration(180L)
                            .withEndAction { seekPreview.visibility = View.GONE; seekPreview.alpha = 1f }.start()
                        return@setOnTouchListener true
                    }
                    if (longPressBoosting) {
                        longPressBoosting = false
                        player?.setPlaybackSpeed(store.playbackSpeed)
                        boostBadge.animate().cancel()
                        boostBadge.animate().alpha(0f).setDuration(160L)
                            .withEndAction { boostBadge.visibility = View.GONE; boostBadge.alpha = 1f }.start()
                    }
                }
            }
            gd.onTouchEvent(ev)
            true
        }

        // Frosted 2.0x boost capsule
        val boostText = SpannableString("●  2.0x 临时加速中").apply {
            setSpan(ForegroundColorSpan(ACCENT), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        boostBadge = TextView(this).apply {
            text = boostText
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
            background = glassPill(20)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            elevation = dp(10).toFloat()
            visibility = View.GONE
        }
        videoContainer.addView(boostBadge, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            topMargin = dp(64)
        })

        // Floating Obsidian-Glass Episode Switch Capsule
        epCapsule = TextView(this).apply {
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
            background = glassPill(20)
            setPadding(dp(14), dp(7), dp(14), dp(7))
            elevation = dp(10).toFloat()
            visibility = View.GONE
        }
        videoContainer.addView(epCapsule, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.TOP or Gravity.END
            setMargins(0, dp(58), dp(14), 0)
        })

        // Double-tap Play/Pause spring glass circle
        centerPulse = TextView(this).apply {
            textSize = 26f
            setTextColor(TEXT)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xCC121826.toInt())
                setStroke(dp(1).coerceAtLeast(1), OUTLINE)
            }
            visibility = View.GONE
            elevation = dp(12).toFloat()
        }
        videoContainer.addView(centerPulse, FrameLayout.LayoutParams(dp(72), dp(72)).apply { gravity = Gravity.CENTER })

        // Horizontal swipe-to-seek frosted preview capsule
        seekPreview = TextView(this).apply {
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
            background = glassPill(18)
            setPadding(dp(18), dp(10), dp(18), dp(10))
            elevation = dp(12).toFloat()
            visibility = View.GONE
        }
        videoContainer.addView(seekPreview, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER
            bottomMargin = dp(48)
        })

        // Anti-misclick unlock pill (visible when screenLocked)
        unlockPill = TextView(this).apply {
            text = "🔒 已锁屏 · 点此解锁"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
            background = glassPill(22, 0xEE182234.toInt(), ACCENT)
            setPadding(dp(18), dp(10), dp(18), dp(10))
            elevation = dp(14).toFloat()
            visibility = View.GONE
            attachPressPhysics(this)
            setOnClickListener { toggleScreenLock() }
        }
        videoContainer.addView(unlockPill, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
            bottomMargin = dp(48)
        })

        hudOverlay = RelativeLayout(this)

        // Top Bar
        topBar = LinearLayout(this).apply {
            id = View.generateViewId()
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xD6080B12.toInt(), 0x80080B12.toInt(), Color.TRANSPARENT)
            )
            setPadding(dp(12), dp(14), dp(12), dp(22))
        }
        val backBtn = TextView(this).apply {
            text = "‹ 返回"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
            background = glassPill(16, 0x88161E2C.toInt())
            setPadding(dp(12), dp(6), dp(12), dp(6))
            attachPressPhysics(this)
            setOnClickListener { finish() }
        }
        titleTv = TextView(this).apply {
            text = series.title
            textSize = 15f
            setTextColor(TEXT)
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(10), 0, dp(8), 0)
        }
        val castBtn = topPill("📺 投电视") { castCurrentToTv() }
        val pipBtn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            topPill("小窗") { tryEnterPip() }
        } else null
        lockBtn = topPill("🔓") { toggleScreenLock() }
        sidebarToggleBtn = topPill("收起侧栏") {
            sidebarCollapsed = !sidebarCollapsed
            applyResponsivePlayerLayout()
            scheduleHudAutoHide()
        }
        favBtn = TextView(this).apply {
            text = if (store.isFavorite(series.id)) "★ 已藏" else "☆ 收藏"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            paintFavPill(store.isFavorite(series.id))
            setPadding(dp(11), dp(6), dp(11), dp(6))
            attachPressPhysics(this)
            setOnClickListener {
                io.execute {
                    val added = account.toggleFavorite(series)
                    main.post {
                        text = if (added) "★ 已藏" else "☆ 收藏"
                        paintFavPill(added)
                        showPlayerOsd(if (added) "已收藏并同步云端" else "已取消收藏")
                    }
                }
            }
        }
        topBar.addView(backBtn)
        topBar.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topBar.addView(castBtn)
        if (pipBtn != null) topBar.addView(pipBtn)
        topBar.addView(lockBtn)
        topBar.addView(sidebarToggleBtn)
        topBar.addView(favBtn)
        hudOverlay.addView(topBar, RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            addRule(RelativeLayout.ALIGN_PARENT_TOP)
        })

        // Status center badge
        statusTv = TextView(this).apply {
            text = "正在加载剧集列表…"
            textSize = 13.5f
            setTextColor(TEXT)
            background = glassPill(16)
            setPadding(dp(16), dp(9), dp(16), dp(9))
            elevation = dp(8).toFloat()
        }
        hudOverlay.addView(statusTv, RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            addRule(RelativeLayout.CENTER_IN_PARENT)
        })

        // Bottom Controls
        bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(0xEB080B12.toInt(), 0xAA080B12.toInt(), Color.TRANSPARENT)
            )
            setPadding(dp(14), dp(26), dp(14), dp(18))
        }
        seekBar = SeekBar(this).apply {
            progressTintList = android.content.res.ColorStateList.valueOf(ACCENT)
            thumbTintList = android.content.res.ColorStateList.valueOf(ACCENT)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(0x44FFFFFF)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(sb: SeekBar?) {
                    userSeeking = true
                    main.removeCallbacks(hideHudRunnable)
                }
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    userSeeking = false
                    player?.seekTo((sb?.progress ?: 0).toLong())
                    scheduleHudAutoHide()
                }
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) timeTv.text = "${fmt(progress.toLong())} / ${fmt((sb?.max ?: 0).toLong())}"
                }
            })
        }
        bottomBar.addView(seekBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val ctrlScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val ctrlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        playPauseBtn = hudAction("暂停", primary = true) { togglePlayPause(); scheduleHudAutoHide() }
        val prevBtn = hudAction("上集") { switchEpisode(episodeIndex - 1); scheduleHudAutoHide() }
        val nextBtn = hudAction("下集") { switchEpisode(episodeIndex + 1); scheduleHudAutoHide() }
        speedBtn = hudAction("${store.playbackSpeed}x") { cycleSpeed(); scheduleHudAutoHide() }
        danmakuBtn = hudAction(if (store.danmakuEnabled) "弹幕:开" else "弹幕:关") {
            toggleDanmaku()
            scheduleHudAutoHide()
        }.apply {
            setOnLongClickListener {
                showDanmakuStyleDialog()
                true
            }
        }
        val commentsBtn = hudAction("热评") {
            if (isDualPaneEligible()) {
                sidebarCollapsed = false
                sidebarTab = 1
                applyResponsivePlayerLayout()
            } else {
                showCommentsDialog()
            }
        }
        val epBtn = hudAction("选集") {
            if (isDualPaneEligible()) {
                sidebarCollapsed = false
                sidebarTab = 0
                applyResponsivePlayerLayout()
            } else {
                showEpisodePicker()
            }
        }
        timeTv = TextView(this).apply {
            text = "00:00 / 00:00"
            textSize = 11.5f
            setTextColor(MUTED)
            setPadding(dp(8), 0, 0, 0)
        }
        ctrlRow.addView(playPauseBtn)
        ctrlRow.addView(prevBtn)
        ctrlRow.addView(nextBtn)
        ctrlRow.addView(speedBtn)
        ctrlRow.addView(danmakuBtn)
        ctrlRow.addView(commentsBtn)
        ctrlRow.addView(epBtn)
        ctrlRow.addView(timeTv)
        ctrlScroll.addView(ctrlRow)
        bottomBar.addView(ctrlScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        hudOverlay.addView(bottomBar, RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
        })

        videoContainer.addView(hudOverlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Tablet Dual-Pane Right Sidebar
        sidebarDivider = View(this).apply { setBackgroundColor(OUTLINE) }
        sidebarContainer = buildSidebarShell()

        outerRoot.addView(videoContainer, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        outerRoot.addView(sidebarDivider, LinearLayout.LayoutParams(dp(1).coerceAtLeast(1), ViewGroup.LayoutParams.MATCH_PARENT))
        outerRoot.addView(sidebarContainer, LinearLayout.LayoutParams(dp(340), ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(outerRoot)
    }

    private fun buildSidebarShell(): LinearLayout {
        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(SIDEBAR_BG)
            setPadding(dp(14), dp(14), dp(14), dp(12))
        }
        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(0xFF151D2C.toInt())
                setStroke(dp(1).coerceAtLeast(1), OUTLINE)
            }
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        sidebarTabBtns.clear()
        listOf("选集", "弹幕/热评", "简介").forEachIndexed { idx, label ->
            val tv = TextView(this).apply {
                text = label
                textSize = 13.5f
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setOnClickListener {
                    sidebarTab = idx
                    renderSidebarContent()
                }
            }
            sidebarTabBtns.add(tv)
            tabBar.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        side.addView(tabBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        sidebarContentHost = FrameLayout(this)
        side.addView(sidebarContentHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = dp(10)
        })
        return side
    }

    private fun renderSidebarContent() {
        if (sidebarContainer.visibility != View.VISIBLE) return
        sidebarTabBtns.forEachIndexed { i, tv ->
            val sel = i == sidebarTab
            tv.setTextColor(if (sel) 0xFF0B0F17.toInt() else MUTED)
            tv.setTypeface(null, if (sel) Typeface.BOLD else Typeface.NORMAL)
            tv.background = if (sel) GradientDrawable().apply {
                cornerRadius = dp(9).toFloat()
                setColor(ACCENT)
            } else null
        }
        sidebarContentHost.removeAllViews()
        when (sidebarTab) {
            0 -> renderSidebarEpisodes()
            1 -> renderSidebarComments()
            else -> renderSidebarInfo()
        }
    }

    private fun renderSidebarEpisodes() {
        val d = detail
        if (d == null || d.episodes.isEmpty()) {
            sidebarContentHost.addView(sidebarHint("正在加载选集列表…"))
            return
        }
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(TextView(this).apply {
            text = "${series.title} · 共 ${d.episodes.size} 集" + if (qualityLabel.isNotBlank()) " · $qualityLabel" else ""
            textSize = 13f
            setTextColor(MUTED)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(2), 0, dp(2), dp(8))
        })
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val cols = 4
        val total = d.episodes.size
        val rows = (total + cols - 1) / cols
        repeat(rows) { r ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = cols.toFloat()
            }
            repeat(cols) { c ->
                val idx = r * cols + c
                if (idx < total) {
                    val active = idx == episodeIndex
                    val btn = TextView(this).apply {
                        text = if (active) "▶ ${idx + 1}" else "${idx + 1}"
                        textSize = 14f
                        setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
                        gravity = Gravity.CENTER
                        setTextColor(if (active) 0xFF0B0F17.toInt() else TEXT)
                        background = if (active) GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat(); setColor(ACCENT)
                        } else glassPill(10, 0xCC182234.toInt(), OUTLINE)
                        setPadding(0, dp(12), 0, dp(12))
                        attachPressPhysics(this)
                        setOnClickListener { switchEpisode(idx) }
                    }
                    row.addView(btn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(dp(4), dp(4), dp(4), dp(4))
                    })
                } else {
                    row.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
                }
            }
            grid.addView(row)
        }
        scroll.addView(grid)
        wrap.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        sidebarContentHost.addView(wrap)
    }

    private fun renderSidebarComments() {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(8))
        }
        topRow.addView(TextView(this).apply {
            text = if (danmakuLoading) "正在拉取本集热评与弹幕…" else "本集观众弹幕 / 热评（共 ${episodeComments.size} 条，点击跳播）"
            textSize = 12f
            setTextColor(MUTED)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        wrap.addView(topRow)

        if (episodeComments.isEmpty()) {
            wrap.addView(sidebarHint(if (danmakuLoading) "加载中…" else "本集暂无观众弹幕评论"))
        } else {
            val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
            val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            episodeComments.take(120).forEach { item ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = glassPill(10, 0xCC161F30.toInt(), OUTLINE)
                    setPadding(dp(10), dp(9), dp(10), dp(9))
                    attachPressPhysics(this)
                    setOnClickListener {
                        player?.seekTo(item.timeMs)
                        showPlayerOsd("已跳转至 ${TabletLayoutSpec.formatTimestamp(item.timeMs)}")
                    }
                }
                row.addView(TextView(this).apply {
                    text = TabletLayoutSpec.formatTimestamp(item.timeMs)
                    textSize = 11f
                    setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
                    setTextColor(ACCENT)
                    setPadding(0, 0, dp(8), 0)
                })
                row.addView(TextView(this).apply {
                    text = item.text
                    textSize = 13f
                    setTextColor(TEXT)
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                list.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                })
            }
            scroll.addView(list)
            wrap.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }
        sidebarContentHost.addView(wrap)
    }

    private fun renderSidebarInfo() {
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(this).apply {
            text = series.title
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
        })
        val meta = listOf(series.badge, series.tags, qualityLabel).filter { it.isNotBlank() }.joinToString("  ·  ")
        if (meta.isNotBlank()) {
            col.addView(TextView(this).apply {
                text = meta
                textSize = 12.5f
                setTextColor(ACCENT)
                setPadding(0, dp(6), 0, dp(10))
            })
        }
        col.addView(TextView(this).apply {
            text = series.description.ifBlank { "暂无剧情简介" }
            textSize = 13.5f
            setTextColor(0xFFCBD5E1.toInt())
            setLineSpacing(dp(4).toFloat(), 1f)
            setPadding(0, 0, 0, dp(14))
        })
        col.addView(TextView(this).apply {
            text = "快捷键：空格暂停 · ↑↓切集 · ←→快进10s · D弹幕 · L锁屏 · S侧栏"
            textSize = 11.5f
            setTextColor(MUTED)
            background = glassPill(10, 0xAA161F30.toInt(), OUTLINE)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        })
        val repoBadge = TextView(this).apply {
            text = "⭐ 免费开源无广告 · ${TabletLayoutSpec.REPO_DISPLAY}"
            textSize = 12f
            setTextColor(0xFF38BDF8.toInt())
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
            background = glassPill(10, 0x1AFF6B4A, 0x66FF6B4A)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setOnClickListener {
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TabletLayoutSpec.REPO_URL))) }
            }
        }
        col.addView(repoBadge, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(12)
        })
        scroll.addView(col)
        sidebarContentHost.addView(scroll)
    }

    private fun sidebarHint(msg: String): TextView = TextView(this).apply {
        text = msg
        textSize = 13f
        setTextColor(MUTED)
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(36), dp(12), dp(36))
    }

    private fun topPill(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 12f
        setTypeface(null, Typeface.BOLD)
        setTextColor(TEXT)
        background = glassPill(16, 0x88161E2C.toInt(), OUTLINE)
        setPadding(dp(10), dp(6), dp(10), dp(6))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.rightMargin = dp(6)
        layoutParams = lp
        attachPressPhysics(this)
        setOnClickListener { onClick() }
    }

    private fun TextView.paintFavPill(added: Boolean) {
        if (added) {
            setTextColor(ACCENT)
            background = glassPill(16, ACCENT_SOFT, ACCENT)
        } else {
            setTextColor(TEXT)
            background = glassPill(16, 0x88161E2C.toInt(), OUTLINE)
        }
    }

    private fun hudAction(label: String, primary: Boolean = false, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 12.5f
        setTypeface(null, if (primary) Typeface.BOLD else Typeface.NORMAL)
        setTextColor(if (primary) 0xFF0B0F17.toInt() else TEXT)
        background = if (primary) GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(ACCENT)
        } else glassPill(10, 0x88182234.toInt(), OUTLINE)
        setPadding(dp(11), dp(6), dp(11), dp(6))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.rightMargin = dp(6)
        layoutParams = lp
        attachPressPhysics(this)
        setOnClickListener { onClick() }
    }

    private fun toggleDanmaku() {
        store.danmakuEnabled = !store.danmakuEnabled
        danmakuBtn.text = if (store.danmakuEnabled) "弹幕:开" else "弹幕:关"
        if (store.danmakuEnabled) {
            danmakuOverlay.visibility = View.VISIBLE
            danmakuOverlay.restyle(currentDanmakuParams())
            if (episodeComments.isNotEmpty()) {
                danmakuOverlay.shutdown()
                danmakuOverlay.append(episodeComments.map { it.timeMs to it.text })
            }
            showPlayerOsd("弹幕已开启（长按可调样式）")
        } else {
            danmakuOverlay.shutdown()
            danmakuOverlay.visibility = View.GONE
            showPlayerOsd("弹幕已关闭")
        }
    }

    private fun showDanmakuStyleDialog() {
        val dlg = Dialog(this)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassPill(18)
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        panel.addView(TextView(this).apply {
            text = "💬 弹幕样式微调"
            textSize = 15.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
            setPadding(0, 0, 0, dp(10))
        })
        fun addRow(label: String, options: List<String>, current: Int, onPick: (Int) -> Unit) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, dp(6))
            }
            row.addView(TextView(this).apply {
                text = label
                textSize = 13f
                setTextColor(MUTED)
                setPadding(0, 0, dp(8), 0)
            })
            options.forEachIndexed { i, opt ->
                row.addView(hudAction(opt, primary = i == current) {
                    onPick(i)
                    danmakuOverlay.restyle(currentDanmakuParams())
                    dlg.dismiss()
                    showDanmakuStyleDialog()
                })
            }
            panel.addView(row)
        }
        addRow("字号：", listOf("小", "中", "大"), store.danmakuSizeIndex) { store.danmakuSizeIndex = it }
        addRow("行数：", listOf("2行", "3行", "5行"), store.danmakuRowsIndex) { store.danmakuRowsIndex = it }
        addRow("透明：", listOf("淡", "中", "浓"), store.danmakuAlphaIndex) { store.danmakuAlphaIndex = it }
        val closeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(10), 0, 0)
        }
        closeRow.addView(hudAction("完成", primary = true) { dlg.dismiss() })
        panel.addView(closeRow)
        dlg.setContentView(panel, ViewGroup.LayoutParams(dp(300), ViewGroup.LayoutParams.WRAP_CONTENT))
        dlg.show()
    }

    private fun showCommentsDialog() {
        val dlg = Dialog(this)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassPill(20)
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        panel.addView(TextView(this).apply {
            text = "💬 第 ${episodeIndex + 1} 集热评 / 弹幕（${episodeComments.size} 条）"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
            setPadding(0, 0, 0, dp(10))
        })
        if (episodeComments.isEmpty()) {
            panel.addView(sidebarHint(if (danmakuLoading) "正在拉取本集弹幕评论…" else "本集暂无观众弹幕评论"))
        } else {
            val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
            val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            episodeComments.take(100).forEach { item ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = glassPill(10, 0xCC161F30.toInt(), OUTLINE)
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    setOnClickListener {
                        dlg.dismiss()
                        player?.seekTo(item.timeMs)
                        showPlayerOsd("已跳转至 ${TabletLayoutSpec.formatTimestamp(item.timeMs)}")
                    }
                }
                row.addView(TextView(this).apply {
                    text = TabletLayoutSpec.formatTimestamp(item.timeMs)
                    textSize = 11f
                    setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
                    setTextColor(ACCENT)
                    setPadding(0, 0, dp(8), 0)
                })
                row.addView(TextView(this).apply {
                    text = item.text
                    textSize = 13f
                    setTextColor(TEXT)
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                list.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                })
            }
            scroll.addView(list)
            panel.addView(scroll, LinearLayout.LayoutParams(dp(320), dp(300)))
        }
        dlg.setContentView(panel)
        dlg.show()
    }

    private fun tryEnterPip() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(9, 16))
                .build()
            enterPictureInPictureMode(params)
        }.onFailure {
            Toast.makeText(this, "当前设备暂不支持画中画小窗", Toast.LENGTH_SHORT).show()
        }
    }

    private fun castCurrentToTv() {
        val savedHost = TabletLayoutSpec.normalizeTvHost(store.tvCastHost)
        if (savedHost == null) {
            val et = EditText(this).apply {
                hint = "如 192.168.1.88（果视电视设置页可见）"
                isSingleLine = true
            }
            AlertDialog.Builder(this)
                .setTitle("📺 推送到客厅果视 TV（:8991）")
                .setMessage("输入同一 Wi-Fi 下客厅电视的局域网 IP，以后点击可一键续播到电视：")
                .setView(et)
                .setPositiveButton("保存并推送") { _, _ ->
                    val norm = TabletLayoutSpec.normalizeTvHost(et.text?.toString().orEmpty())
                    if (norm == null) {
                        Toast.makeText(this, "请输入有效的局域网 IP", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }
                    store.tvCastHost = norm
                    sendCastRequest(norm)
                }
                .setNegativeButton("取消", null)
                .show()
        } else {
            sendCastRequest(savedHost)
        }
    }

    private fun sendCastRequest(tvBaseUrl: String) {
        val epNum = episodeIndex + 1
        showPlayerOsd("正在推送第 $epNum 集到客厅电视…")
        io.execute {
            val body = JSONObject()
                .put("bookId", series.id)
                .put("title", series.title)
                .put("episode", epNum)
                .toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url("$tvBaseUrl/api/play")
                .post(body)
                .build()
            val res = runCatching {
                repository.http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw java.io.IOException("HTTP ${resp.code}")
                }
            }
            main.post {
                res.onSuccess {
                    player?.pause()
                    showPlayerOsd("📺 已推送第 $epNum 集到客厅果视 TV", 2600L)
                }.onFailure { e ->
                    Toast.makeText(this, "推送电视失败（$tvBaseUrl）：${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun startDanmakuFetch(videoId: String, seriesId: String, ticket: Int) {
        danmakuOverlay.shutdown()
        episodeComments = emptyList()
        danmakuLoading = true
        renderSidebarContent()

        io.execute {
            val seen = HashSet<String>()
            val collected = ArrayList<DanmakuItem>()
            var cursor = 0L
            for (page in 0 until 6) {
                if (ticket != playGeneration || isFinishing) return@execute
                val pageRes = runCatching {
                    repository.danmakuPage(videoId, seriesId, cursor, 120_000L)
                }.getOrNull() ?: break
                val fresh = pageRes.items.filter { seen.add(it.id) }
                if (fresh.isNotEmpty()) {
                    collected.addAll(fresh)
                    val sortedCopy = collected.sortedBy { it.timeMs }
                    main.post {
                        if (ticket != playGeneration || isFinishing) return@post
                        episodeComments = sortedCopy
                        if (store.danmakuEnabled && !inPipMode) {
                            danmakuOverlay.append(fresh.map { it.timeMs to it.text })
                        }
                        if (sidebarTab == 1) renderSidebarContent()
                    }
                }
                if (pageRes.nextCursorMs <= cursor) break
                cursor = pageRes.nextCursorMs
            }
            main.post {
                if (ticket != playGeneration || isFinishing) return@post
                danmakuLoading = false
                if (sidebarTab == 1) renderSidebarContent()
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    if (!screenLocked) {
                        togglePlayPause()
                        pulseCenter(if (player?.isPlaying == true) "▶" else "⏸")
                    }
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_PAGE_UP -> {
                    if (!screenLocked) switchEpisode(episodeIndex - 1)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> {
                    if (!screenLocked) switchEpisode(episodeIndex + 1)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (!screenLocked) seekByDelta(-10_000L)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (!screenLocked) seekByDelta(10_000L)
                    return true
                }
                KeyEvent.KEYCODE_D -> {
                    if (!screenLocked) toggleDanmaku()
                    return true
                }
                KeyEvent.KEYCODE_L -> {
                    toggleScreenLock()
                    return true
                }
                KeyEvent.KEYCODE_S -> {
                    if (isDualPaneEligible()) {
                        sidebarCollapsed = !sidebarCollapsed
                        applyResponsivePlayerLayout()
                    }
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun seekByDelta(deltaMs: Long) {
        val p = player ?: return
        val dur = p.duration.takeIf { it > 0L } ?: return
        val next = (p.currentPosition + deltaMs).coerceIn(0L, dur)
        p.seekTo(next)
        val sign = if (deltaMs >= 0) "+" else ""
        showPlayerOsd("${if (deltaMs >= 0) "⏩" else "⏪"} ${fmt(next)} / ${fmt(dur)} (${sign}${deltaMs / 1000}s)")
    }

    private fun loadDetailAndPlay() {
        io.execute {
            val res = runCatching { repository.detail(series.id, ContentType.SHORT) }
            main.post {
                res.onSuccess { d ->
                    detail = d
                    if (d.episodes.isEmpty()) {
                        statusTv.text = "暂无可播剧集"
                        return@onSuccess
                    }
                    val saved = store.progressFor(series.id)
                    val startIdx = (saved?.episodeIndex ?: 0).coerceIn(0, d.episodes.lastIndex)
                    val startPos = if (saved != null && saved.episodeIndex == startIdx) saved.positionMs else 0L
                    renderSidebarContent()
                    playEpisode(startIdx, startPos)
                }.onFailure { e ->
                    statusTv.text = "加载剧集失败：${e.message}"
                }
            }
        }
    }

    private fun switchEpisode(targetIdx: Int) {
        val d = detail ?: return
        if (targetIdx !in d.episodes.indices) {
            Toast.makeText(this, if (targetIdx < 0) "已经是第 1 集了" else "已经是最后一集了", Toast.LENGTH_SHORT).show()
            return
        }
        saveCurrentProgress()
        playEpisode(targetIdx, 0L)
    }

    private fun playEpisode(idx: Int, startPosMs: Long) {
        val d = detail ?: return
        episodeIndex = idx.coerceIn(0, d.episodes.lastIndex)
        val ep = d.episodes[episodeIndex]
        val ticket = ++playGeneration

        titleTv.text = "${series.title} · 第 ${episodeIndex + 1}/${d.episodes.size} 集"
        showEpisodeCapsule(episodeIndex + 1, d.episodes.size)
        statusTv.visibility = View.VISIBLE
        statusTv.text = "正在解析第 ${episodeIndex + 1} 集…"
        renderSidebarContent()
        startDanmakuFetch(ep, series.id, ticket)

        releaseActiveVideo()
        io.execute {
            val res = runCatching {
                val tiers = repository.playbackTiers(ep, store.maxQuality, ContentType.SHORT)
                val pick = tiers.filter { it.qualityValue in 1..store.maxQuality }.maxByOrNull { it.qualityValue }
                    ?: tiers.minByOrNull { it.qualityValue }
                    ?: throw java.io.IOException("未取得可播片源")
                val rv = RemoteVideo(repository.http, pick)
                rv.prepare()
                rv to pick.quality
            }
            main.post {
                if (ticket != playGeneration || isFinishing) {
                    res.getOrNull()?.first?.close()
                    return@post
                }
                res.onSuccess { (rv, q) ->
                    activeVideo = rv
                    qualityLabel = q
                    if (sidebarTab == 0 || sidebarTab == 2) renderSidebarContent()
                    val p = ensurePlayer()
                    val dsFactory = DataSource.Factory { MobileVideoDataSource(rv) }
                    val mediaItem = MediaItem.Builder()
                        .setMediaId(ep)
                        .setUri(Uri.parse("https://guotelly.local/${ep}.mp4"))
                        .build()
                    val source = ProgressiveMediaSource.Factory(dsFactory).createMediaSource(mediaItem)
                    p.setMediaSource(source, startPosMs)
                    p.setPlaybackSpeed(store.playbackSpeed)
                    p.prepare()
                    p.playWhenReady = true
                }.onFailure { e ->
                    statusTv.visibility = View.VISIBLE
                    statusTv.text = "起播失败：${e.message}"
                }
            }
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        val load = DefaultLoadControl.Builder()
            .setBufferDurationsMs(12_000, 25_000, 800, 1_500)
            .setTargetBufferBytes(10 * 1024 * 1024)
            .build()
        val renderers = DefaultRenderersFactory(this).setEnableDecoderFallback(true)
        return ExoPlayer.Builder(this, renderers)
            .setLoadControl(load)
            .build()
            .also { p ->
                player = p
                playerView.player = p
                p.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    true
                )
                p.setHandleAudioBecomingNoisy(true)
                p.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        when (state) {
                            Player.STATE_READY -> {
                                statusTv.visibility = View.GONE
                                playPauseBtn.text = if (p.isPlaying) "暂停" else "播放"
                                scheduleHudAutoHide()
                            }
                            Player.STATE_ENDED -> {
                                saveCurrentProgress()
                                val d = detail
                                if (d != null && episodeIndex + 1 < d.episodes.size) {
                                    playEpisode(episodeIndex + 1, 0L)
                                }
                            }
                        }
                    }
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        playPauseBtn.text = if (isPlaying) "暂停" else "播放"
                        if (isPlaying) scheduleHudAutoHide() else main.removeCallbacks(hideHudRunnable)
                    }
                })
            }
    }

    private fun togglePlayPause() {
        val p = player ?: return
        if (p.isPlaying) p.pause() else p.play()
    }

    private fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val idx = speeds.indexOfFirst { abs(it - store.playbackSpeed) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        store.playbackSpeed = next
        player?.setPlaybackSpeed(next)
        speedBtn.text = "${next}x"
        showPlayerOsd("倍速  ${next}x")
    }

    private fun showEpisodePicker() {
        val d = detail ?: return
        val total = d.episodes.size
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassPill(20)
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        val header = TextView(this).apply {
            text = "${series.title}  ·  共 $total 集" + if (qualityLabel.isNotBlank()) " · $qualityLabel" else ""
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, 0, 0, dp(12))
        }
        panel.addView(header)

        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val cols = 4
        val rows = (total + cols - 1) / cols
        repeat(rows) { r ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = cols.toFloat()
            }
            repeat(cols) { c ->
                val idx = r * cols + c
                if (idx < total) {
                    val active = idx == episodeIndex
                    val btn = TextView(this).apply {
                        text = if (active) "▶ ${idx + 1}" else "${idx + 1}"
                        textSize = 13.5f
                        setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
                        gravity = Gravity.CENTER
                        setTextColor(if (active) 0xFF0B0F17.toInt() else TEXT)
                        background = if (active) GradientDrawable().apply {
                            cornerRadius = dp(10).toFloat(); setColor(ACCENT)
                        } else glassPill(10, 0xCC182234.toInt(), OUTLINE)
                        setPadding(0, dp(10), 0, dp(10))
                        attachPressPhysics(this)
                        setOnClickListener {
                            dialog.dismiss()
                            switchEpisode(idx)
                        }
                    }
                    row.addView(btn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(dp(4), dp(4), dp(4), dp(4))
                    })
                } else {
                    row.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
                }
            }
            grid.addView(row)
        }
        scroll.addView(grid)
        panel.addView(scroll, LinearLayout.LayoutParams(dp(312), dp(280)))
        dialog.setContentView(panel)
        dialog.show()
    }

    private fun saveCurrentProgress() {
        val d = detail ?: return
        val ep = d.episodes.getOrNull(episodeIndex) ?: return
        val p = player ?: return
        val pos = p.currentPosition.coerceAtLeast(0L)
        val dur = p.duration.coerceAtLeast(0L)
        val item = MobileWatchItem(
            series = series,
            episodeId = ep,
            episodeIndex = episodeIndex,
            positionMs = pos,
            durationMs = dur,
            updatedAt = System.currentTimeMillis(),
            fromCloud = false
        )
        store.saveLocalProgress(item)
        val epCount = d.episodes.size
        io.execute { account.uploadProgressAsync(item, epCount) }
    }

    private fun releaseActiveVideo() {
        runCatching { activeVideo?.close() }
        activeVideo = null
    }

    override fun onPause() {
        saveCurrentProgress()
        val keepPlayingInPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode
        if (!keepPlayingInPip) {
            player?.pause()
        }
        super.onPause()
    }

    override fun onDestroy() {
        main.removeCallbacks(tickRunnable)
        main.removeCallbacks(hideHudRunnable)
        main.removeCallbacks(hideEpCapsuleRunnable)
        main.removeCallbacks(hideUnlockPillRunnable)
        danmakuOverlay.shutdown()
        saveCurrentProgress()
        runCatching { player?.release() }
        player = null
        releaseActiveVideo()
        io.shutdownNow()
        super.onDestroy()
    }

    private fun fmt(ms: Long): String = TabletLayoutSpec.formatTimestamp(ms)
}
