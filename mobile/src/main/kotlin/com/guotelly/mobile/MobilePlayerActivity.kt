// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.mobile

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.*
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
import com.hongguotv.core.Detail
import com.hongguotv.core.RemoteVideo
import com.hongguotv.core.Series
import java.util.concurrent.Executors
import kotlin.math.abs

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class MobilePlayerActivity : Activity() {
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newFixedThreadPool(2)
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
    private var qualityLabel = ""

    private lateinit var playerView: PlayerView
    private lateinit var hudOverlay: RelativeLayout
    private lateinit var titleTv: TextView
    private lateinit var statusTv: TextView
    private lateinit var boostBadge: TextView
    private lateinit var favBtn: TextView
    private lateinit var speedBtn: TextView
    private lateinit var playPauseBtn: TextView
    private lateinit var timeTv: TextView
    private lateinit var seekBar: SeekBar
    private var userSeeking = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            val p = player
            if (p != null && !userSeeking) {
                val dur = p.duration.coerceAtLeast(0L)
                val pos = p.currentPosition.coerceAtLeast(0L)
                if (dur > 0) {
                    seekBar.max = dur.toInt()
                    seekBar.progress = pos.toInt()
                    timeTv.text = "${fmt(pos)} / ${fmt(dur)}"
                }
            }
            main.postDelayed(this, 500)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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
        main.post(tickRunnable)
        loadDetailAndPlay()
    }

    private fun buildUi() {
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        playerView = PlayerView(this).apply {
            useController = false
            setBackgroundColor(Color.BLACK)
        }
        root.addView(playerView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Gesture detector: tap, double-tap, long-press 2x, vertical swipe episode switch
        val gd = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                hudVisible = !hudVisible
                hudOverlay.visibility = if (hudVisible) View.VISIBLE else View.GONE
                return true
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                togglePlayPause()
                return true
            }
            override fun onLongPress(e: MotionEvent) {
                val p = player ?: return
                longPressBoosting = true
                p.setPlaybackSpeed(2.0f)
                boostBadge.visibility = View.VISIBLE
            }
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (e1 == null) return false
                val dy = e2.y - e1.y
                val dx = e2.x - e1.x
                if (abs(dy) > dp(60) && abs(dy) > abs(dx) * 1.4f) {
                    if (dy < 0) switchEpisode(episodeIndex + 1) else switchEpisode(episodeIndex - 1)
                    return true
                }
                return false
            }
        })
        playerView.setOnTouchListener { _, ev ->
            if ((ev.action == MotionEvent.ACTION_UP || ev.action == MotionEvent.ACTION_CANCEL) && longPressBoosting) {
                longPressBoosting = false
                player?.setPlaybackSpeed(store.playbackSpeed)
                boostBadge.visibility = View.GONE
            }
            gd.onTouchEvent(ev)
            true
        }

        boostBadge = TextView(this).apply {
            text = "⚡ 2.0x 临时加速中"
            textSize = 13f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply { cornerRadius = dp(16).toFloat(); setColor(0xAA0F172A.toInt()) }
            setPadding(dp(14), dp(6), dp(14), dp(6))
            visibility = View.GONE
        }
        root.addView(boostBadge, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            topMargin = dp(64)
        })

        hudOverlay = RelativeLayout(this)

        // Top Bar
        val topBar = LinearLayout(this).apply {
            id = View.generateViewId()
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0x88000000.toInt())
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val backBtn = TextView(this).apply {
            text = "← 返回"
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(dp(6), dp(6), dp(12), dp(6))
            setOnClickListener { finish() }
        }
        titleTv = TextView(this).apply {
            text = series.title
            textSize = 15f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
        }
        favBtn = TextView(this).apply {
            text = if (store.isFavorite(series.id)) "★ 已藏" else "☆ 收藏"
            textSize = 13f
            setTextColor(0xFF38BDF8.toInt())
            setPadding(dp(10), dp(6), dp(6), dp(6))
            setOnClickListener {
                io.execute {
                    val added = account.toggleFavorite(series)
                    main.post {
                        text = if (added) "★ 已藏" else "☆ 收藏"
                        Toast.makeText(this@MobilePlayerActivity, if (added) "已收藏并同步" else "已取消收藏", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        topBar.addView(backBtn)
        topBar.addView(titleTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topBar.addView(favBtn)
        hudOverlay.addView(topBar, RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            addRule(RelativeLayout.ALIGN_PARENT_TOP)
        })

        // Status center text
        statusTv = TextView(this).apply {
            text = "正在加载剧集列表…"
            textSize = 14f
            setTextColor(0xFFE2E8F0.toInt())
            background = GradientDrawable().apply { cornerRadius = dp(10).toFloat(); setColor(0xAA0F172A.toInt()) }
            setPadding(dp(14), dp(8), dp(14), dp(8))
        }
        hudOverlay.addView(statusTv, RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            addRule(RelativeLayout.CENTER_IN_PARENT)
        })

        // Bottom Controls
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0x99000000.toInt())
            setPadding(dp(14), dp(10), dp(14), dp(16))
        }
        seekBar = SeekBar(this).apply {
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(sb: SeekBar?) { userSeeking = true }
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    userSeeking = false
                    player?.seekTo((sb?.progress ?: 0).toLong())
                }
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) timeTv.text = "${fmt(progress.toLong())} / ${fmt((sb?.max ?: 0).toLong())}"
                }
            })
        }
        bottom.addView(seekBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val ctrlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, 0)
        }
        playPauseBtn = hudAction("暂停") { togglePlayPause() }
        val prevBtn = hudAction("上集") { switchEpisode(episodeIndex - 1) }
        val nextBtn = hudAction("下集") { switchEpisode(episodeIndex + 1) }
        speedBtn = hudAction("${store.playbackSpeed}x") { cycleSpeed() }
        val epBtn = hudAction("选集") { showEpisodePicker() }
        timeTv = TextView(this).apply {
            text = "00:00 / 00:00"
            textSize = 11f
            setTextColor(0xFFCBD5E1.toInt())
            gravity = Gravity.END
        }
        ctrlRow.addView(playPauseBtn)
        ctrlRow.addView(prevBtn)
        ctrlRow.addView(nextBtn)
        ctrlRow.addView(speedBtn)
        ctrlRow.addView(epBtn)
        ctrlRow.addView(timeTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bottom.addView(ctrlRow)

        hudOverlay.addView(bottom, RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
        })

        root.addView(hudOverlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)
    }

    private fun hudAction(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 13f
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply { cornerRadius = dp(8).toFloat(); setColor(0x55334155) }
        setPadding(dp(10), dp(6), dp(10), dp(6))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.rightMargin = dp(6)
        layoutParams = lp
        setOnClickListener { onClick() }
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
        statusTv.visibility = View.VISIBLE
        statusTv.text = "正在解析第 ${episodeIndex + 1} 集…"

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
        Toast.makeText(this, "倍速：${next}x", Toast.LENGTH_SHORT).show()
    }

    private fun showEpisodePicker() {
        val d = detail ?: return
        val total = d.episodes.size
        val labels = Array(total) { i ->
            val mark = if (i == episodeIndex) "  ▶ 正在播放" else ""
            "第 ${i + 1} 集$mark"
        }
        AlertDialog.Builder(this)
            .setTitle("${series.title}（共 $total 集 · $qualityLabel）")
            .setItems(labels) { _, which -> switchEpisode(which) }
            .show()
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
        player?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        main.removeCallbacks(tickRunnable)
        saveCurrentProgress()
        runCatching { player?.release() }
        player = null
        releaseActiveVideo()
        io.shutdownNow()
        super.onDestroy()
    }

    private fun fmt(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return "%02d:%02d".format(s / 60, s % 60)
    }
}
