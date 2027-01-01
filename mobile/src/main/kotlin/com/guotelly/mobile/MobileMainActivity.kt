// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.mobile

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.*
import com.hongguotv.core.ContentRepository
import com.hongguotv.core.ContentType
import com.hongguotv.core.PlaybackConfigStore
import com.hongguotv.core.RankBoard
import com.hongguotv.core.Series
import java.util.concurrent.Executors

class MobileMainActivity : Activity() {
    companion object {
        const val BG = 0xFF090C12.toInt()
        const val CARD = 0xFF141B26.toInt()
        const val BAR = 0xFF0D121C.toInt()
        const val ACCENT = 0xFFFF6B4A.toInt()
        const val OUTLINE = 0x1FFFFFFF
        const val TEXT = 0xFFF5F7FA.toInt()
        const val MUTED = 0xFF94A3B8.toInt()
    }

    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newFixedThreadPool(3)
    private val repository = ContentRepository()
    private lateinit var store: MobileStore
    private lateinit var images: MobileImageLoader
    private lateinit var account: MobileAccountManager

    private lateinit var contentHost: FrameLayout
    private val navButtons = ArrayList<TextView>()
    private var activeTab = 0 // 0=首页 1=书架 2=搜索 3=我的
    private var usingSideRail = false
    private var heroPosterRef: ImageView? = null
    private var homeMode = 0 // 0=短剧推荐 1=漫剧 2=热播榜
    private var cachedHome: List<Series> = emptyList()
    private var qrPolling = false

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun screenWidthDp(): Int = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
    private fun screenHeightDp(): Int = (resources.displayMetrics.heightPixels / resources.displayMetrics.density).toInt()
    private fun smallestWidthDp(): Int = resources.configuration.smallestScreenWidthDp
    private fun isTabletDevice(): Boolean = TabletLayoutSpec.isTablet(smallestWidthDp())
    private fun availableContentWidthDp(): Int =
        if (usingSideRail) (screenWidthDp() - TabletLayoutSpec.sideRailWidthDp(screenWidthDp())).coerceAtLeast(320)
        else screenWidthDp()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        store = MobileStore(this)
        images = MobileImageLoader(this, repository.http)
        account = MobileAccountManager(repository.http, store)

        images.onBitmapApplied = { iv, bmp ->
            if (activeTab == 0 && iv === heroPosterRef) {
                applyAmbientGlow(contentHost, bmp)
            }
        }
        rebuildRootShell()
        switchTab(0)

        // Silent cloud sync on startup if logged in
        if (account.isLoggedIn()) {
            io.execute { runCatching { account.syncNow() } }
        }
        contentHost.post { maybeShowWelcomeDialog() }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        rebuildRootShell()
        switchTab(activeTab)
    }

    private fun rebuildRootShell() {
        val wDp = screenWidthDp()
        val hDp = screenHeightDp()
        usingSideRail = TabletLayoutSpec.useSideRail(wDp, hDp, smallestWidthDp())
        contentHost = FrameLayout(this)

        val root = if (usingSideRail) {
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(BG)
                addView(buildSideRail(), LinearLayout.LayoutParams(dp(TabletLayoutSpec.sideRailWidthDp(wDp)), ViewGroup.LayoutParams.MATCH_PARENT))
                addView(View(this@MobileMainActivity).apply { setBackgroundColor(OUTLINE) }, LinearLayout.LayoutParams(dp(1).coerceAtLeast(1), ViewGroup.LayoutParams.MATCH_PARENT))
                addView(contentHost, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
            }
        } else {
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(BG)
                addView(contentHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
                addView(buildBottomBar(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
            }
        }
        setContentView(root)
    }

    private fun buildSideRail(): View {
        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BAR)
            setPadding(dp(12), dp(18), dp(12), dp(14))
        }
        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), 0, dp(4), dp(16))
        }
        brandRow.addView(TextView(this).apply {
            text = "果视"
            textSize = 21f
            setTextColor(TEXT)
            setTypeface(null, Typeface.BOLD)
        })
        brandRow.addView(TextView(this).apply {
            text = "Pad"
            textSize = 11f
            setTextColor(0xFF0B0F17.toInt())
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = dp(6).toFloat()
                setColor(ACCENT)
            }
            setPadding(dp(6), dp(2), dp(6), dp(2))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(8)
        })
        rail.addView(brandRow)

        val labels = listOf("🏠  首页", "📚  书架", "🔍  搜索", "👤  我的")
        navButtons.clear()
        labels.forEachIndexed { idx, label ->
            val tv = TextView(this).apply {
                text = label
                textSize = 15.5f
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                setPadding(dp(14), dp(12), dp(12), dp(12))
                setOnClickListener { switchTab(idx) }
                attachPressPhysics(this)
            }
            navButtons.add(tv)
            rail.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)).apply {
                topMargin = dp(6)
            })
        }

        rail.addView(Space(this), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Permanent open-source branding card at the bottom of the tablet rail
        val repoCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(0x1AFF6B4A)
                setStroke(dp(1).coerceAtLeast(1), 0x66FF6B4A)
            }
            setPadding(dp(10), dp(10), dp(10), dp(10))
            attachPressPhysics(this)
            setOnClickListener { openUrl(TabletLayoutSpec.REPO_URL) }
            setOnLongClickListener { copyRepoUrl(); true }
        }
        repoCard.addView(TextView(this).apply {
            text = "⭐ 免费开源 · 无广告"
            textSize = 11.5f
            setTextColor(ACCENT)
            setTypeface(null, Typeface.BOLD)
        })
        repoCard.addView(TextView(this).apply {
            text = TabletLayoutSpec.REPO_DISPLAY
            textSize = 10.5f
            setTextColor(TEXT)
            maxLines = 2
            setPadding(0, dp(3), 0, 0)
        })
        repoCard.addView(TextView(this).apply {
            text = "点击访问 · 长按复制"
            textSize = 9.5f
            setTextColor(MUTED)
            setPadding(0, dp(2), 0, 0)
        })
        rail.addView(repoCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return rail
    }

    private fun openUrl(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))) }
    }

    private fun copyRepoUrl() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("GuoTelly Repo", TabletLayoutSpec.REPO_URL))
        Toast.makeText(this, "已复制仓库地址：${TabletLayoutSpec.REPO_DISPLAY}", Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        store.reload()
        if (activeTab == 1 || activeTab == 3) switchTab(activeTab)
    }

    override fun onDestroy() {
        qrPolling = false
        account.cancelQr()
        images.shutdown()
        io.shutdownNow()
        super.onDestroy()
    }

    private fun buildBottomBar(): View {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(BAR) }
        wrap.addView(View(this).apply { setBackgroundColor(OUTLINE) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        val labels = listOf("首页", "书架", "搜索", "我的")
        navButtons.clear()
        labels.forEachIndexed { idx, label ->
            val tv = TextView(this).apply {
                text = label
                textSize = 14f
                gravity = Gravity.CENTER
                setOnClickListener { switchTab(idx) }; attachPressPhysics(this)
            }
            navButtons.add(tv)
            bar.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        }
        wrap.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    private fun attachPressPhysics(v: View) {
        v.setOnTouchListener { view, ev ->
            when (ev.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90L).start()
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> view.animate().scaleX(1f).scaleY(1f).setDuration(210L).setInterpolator(android.view.animation.OvershootInterpolator(1.5f)).start()
            }
            false
        }
    }

    private fun switchTab(idx: Int) {
        activeTab = idx
        contentHost.animate().cancel()
        contentHost.alpha = 0f
        contentHost.translationY = dp(8).toFloat()
        contentHost.animate().alpha(1f).translationY(0f).setDuration(200L).setInterpolator(android.view.animation.DecelerateInterpolator(2.0f)).start()
        navButtons.forEachIndexed { i, tv ->
            tv.setTextColor(if (i == idx) TEXT else MUTED)
            tv.background = if (i == idx) GradientDrawable().apply {
                setColor(0x2EFF6B4A)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), ACCENT)
            } else null
            tv.setTypeface(null, if (i == idx) Typeface.BOLD else Typeface.NORMAL)
        }
        contentHost.removeAllViews()
        when (idx) {
            0 -> renderHome()
            1 -> renderShelf()
            2 -> renderSearch()
            3 -> renderMine()
        }
    }

    private fun pillBg(selected: Boolean): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dp(16).toFloat()
        setColor(if (selected) ACCENT else CARD)
        if (!selected) setStroke(dp(1).coerceAtLeast(1), OUTLINE)
    }

    private fun cardBg(radiusDp: Int = 12): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dp(radiusDp).toFloat()
        setColor(CARD)
        setStroke(dp(1).coerceAtLeast(1), OUTLINE)
    }

    private fun extractAmbientColor(bitmap: android.graphics.Bitmap): Int {
        if (bitmap.isRecycled || bitmap.width < 4 || bitmap.height < 4) return 0xFF121927.toInt()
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
                if (maxC in 36..240 && (maxC - minC) > 18) {
                    rSum += r; gSum += g; bSum += b; count++
                }
                x += stepX
            }
            y += stepY
        }
        if (count == 0L) return 0xFF121927.toInt()
        val hsv = FloatArray(3)
        Color.RGBToHSV((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt(), hsv)
        hsv[1] = hsv[1].coerceIn(0.28f, 0.56f)
        hsv[2] = hsv[2].coerceIn(0.18f, 0.27f)
        return Color.HSVToColor(hsv)
    }

    private fun applyAmbientGlow(target: View, bitmap: android.graphics.Bitmap) {
        val tint = extractAmbientColor(bitmap)
        val next = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(tint, 0xFF0C1019.toInt(), BG)
        )
        val current = target.background ?: GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0xFF121927.toInt(), BG, BG)
        )
        val td = android.graphics.drawable.TransitionDrawable(arrayOf(current, next)).apply {
            isCrossFadeEnabled = true
        }
        target.background = td
        td.startTransition(420)
    }

    private fun buildMobileShimmerGrid(cols: Int = 3, rows: Int = 3): View {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        repeat(rows) { r ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = cols.toFloat()
            }
            repeat(cols) { c ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = cardBg(10)
                    setPadding(dp(4), dp(4), dp(4), dp(8))
                    alpha = 0.55f
                    android.animation.ObjectAnimator.ofFloat(this, View.ALPHA, 0.40f, 0.92f, 0.40f).apply {
                        duration = 1350L
                        startDelay = ((r * cols + c) * 90L) % 600L
                        repeatCount = android.animation.ValueAnimator.INFINITE
                        interpolator = android.view.animation.AccelerateDecelerateInterpolator()
                        start()
                    }
                }
                val poster = View(this).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(8).toFloat()
                        setColor(0xFF1E293B.toInt())
                    }
                }
                card.addView(poster, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(148)))
                val line1 = View(this).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(4).toFloat()
                        setColor(0xFF233046.toInt())
                    }
                }
                card.addView(line1, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(10)).apply {
                    topMargin = dp(8); leftMargin = dp(2); rightMargin = dp(18)
                })
                row.addView(card, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(dp(4), dp(4), dp(4), dp(6))
                })
            }
            root.addView(row)
        }
        return root
    }

    private fun renderHome() {
        contentHost.removeAllViews()
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        // Header + Mode Pills
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(8))
        }
        val title = TextView(this).apply {
            text = "果视"
            textSize = 20f
            setTextColor(TEXT)
            setTypeface(null, Typeface.BOLD)
        }
        top.addView(title)

        val pills = listOf("推荐", "漫剧", "热播榜")
        pills.forEachIndexed { idx, name ->
            val p = TextView(this).apply {
                text = name
                textSize = if (isTabletDevice()) 14.5f else 13f
                setTextColor(if (homeMode == idx) 0xFF0B0F17.toInt() else TEXT)
                background = pillBg(homeMode == idx)
                setPadding(dp(if (isTabletDevice()) 15 else 12), dp(if (isTabletDevice()) 7 else 5), dp(if (isTabletDevice()) 15 else 12), dp(if (isTabletDevice()) 7 else 5))
                setOnClickListener {
                    if (homeMode != idx) {
                        homeMode = idx
                        cachedHome = emptyList()
                        renderHome()
                    }
                }
            }
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.leftMargin = dp(10)
            top.addView(p, lp)
        }
        top.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        if (!usingSideRail) {
            val repoPill = TextView(this).apply {
                text = "★ 开源"
                textSize = 11.5f
                setTextColor(ACCENT)
                setTypeface(null, Typeface.BOLD)
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(0x1FFF6B4A)
                    setStroke(dp(1).coerceAtLeast(1), 0x66FF6B4A)
                }
                setPadding(dp(9), dp(4), dp(9), dp(4))
                attachPressPhysics(this)
                setOnClickListener { openUrl(TabletLayoutSpec.REPO_URL) }
                setOnLongClickListener { copyRepoUrl(); true }
            }
            top.addView(repoPill)
        } else {
            val repoLabel = TextView(this).apply {
                text = "开源免费 · ${TabletLayoutSpec.REPO_DISPLAY}"
                textSize = 12f
                setTextColor(MUTED)
                background = cardBg(14)
                setPadding(dp(12), dp(5), dp(12), dp(5))
                attachPressPhysics(this)
                setOnClickListener { openUrl(TabletLayoutSpec.REPO_URL) }
                setOnLongClickListener { copyRepoUrl(); true }
            }
            top.addView(repoLabel)
        }
        wrap.addView(top)

        val scroll = ScrollView(this)
        val gridContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(4), dp(10), dp(16))
        }
        scroll.addView(gridContainer)
        wrap.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(wrap)

        if (cachedHome.isNotEmpty()) {
            fillPosterGrid(gridContainer, cachedHome, showRank = homeMode == 2)
            return
        }
        gridContainer.addView(buildMobileShimmerGrid(TabletLayoutSpec.posterColumns(availableContentWidthDp()), 3))

        val reqMode = homeMode
        io.execute {
            val result = runCatching {
                when (reqMode) {
                    0 -> repository.home(page = 1, type = ContentType.SHORT).items
                    1 -> repository.home(page = 1, type = ContentType.COMIC).items
                    else -> repository.ranking(RankBoard.HOT).items
                }
            }
            main.post {
                if (activeTab != 0 || homeMode != reqMode) return@post
                gridContainer.removeAllViews()
                result.onSuccess { list ->
                    cachedHome = list
                    if (list.isEmpty()) {
                        gridContainer.addView(emptyHint("暂无内容，点击顶部标签重试"))
                    } else {
                        fillPosterGrid(gridContainer, list, showRank = reqMode == 2)
                        gridContainer.alpha = 0f
                        gridContainer.translationY = dp(8).toFloat()
                        gridContainer.animate().alpha(1f).translationY(0f).setDuration(240L).setInterpolator(android.view.animation.DecelerateInterpolator(2.2f)).start()
                    }
                }.onFailure { err ->
                    gridContainer.addView(emptyHint("加载失败：${err.message ?: "请检查网络"}"))
                }
            }
        }
    }

    private fun rankBadgeBg(rank: Int): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dp(7).toFloat()
        val bg = when (rank) {
            1 -> Color.rgb(234, 179, 8)
            2 -> Color.rgb(203, 213, 225)
            3 -> Color.rgb(205, 127, 75)
            else -> Color.argb(212, 12, 17, 28)
        }
        setColor(bg)
        if (rank > 3) setStroke(dp(1).coerceAtLeast(1), OUTLINE)
    }

    private fun fillPosterGrid(container: LinearLayout, items: List<Series>, showRank: Boolean = false) {
        val availDp = availableContentWidthDp()
        val cols = TabletLayoutSpec.posterColumns(availDp)
        val gapDp = if (isTabletDevice()) 10 else 6
        val padDp = 20
        val cardWDp = ((availDp - padDp - gapDp * (cols - 1)) / cols).coerceAtLeast(92)
        val posterH = dp((cardWDp * 4) / 3)
        val titleSp = if (isTabletDevice()) 13.5f else 12f
        val badgeSp = if (isTabletDevice()) 11f else 10f

        var i = 0
        while (i < items.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 0, 0, dp(if (isTabletDevice()) 12 else 10))
            }
            for (c in 0 until cols) {
                val idx = i + c
                if (idx < items.size) {
                    val s = items[idx]
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        background = cardBg(10)
                        setPadding(dp(4), dp(4), dp(4), dp(7))
                        attachPressPhysics(this)
                        setOnClickListener { openPlayer(s) }
                        setOnLongClickListener { showDramaDetailSheet(s); true }
                    }
                    val posterWrap = FrameLayout(this)
                    val img = ImageView(this).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        outlineProvider = object : android.view.ViewOutlineProvider() {
                            override fun getOutline(v: View, o: android.graphics.Outline) { o.setRoundRect(0, 0, v.width, v.height, dp(10).toFloat()) }
                        }
                        clipToOutline = true
                        setBackgroundColor(0xFF1E293B.toInt())
                    }
                    posterWrap.addView(img, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                    if (showRank) {
                        val rank = idx + 1
                        val medal = TextView(this).apply {
                            text = if (rank <= 3) "TOP $rank" else "#$rank"
                            textSize = if (isTabletDevice()) 11f else 10f
                            setTypeface(null, Typeface.BOLD)
                            setTextColor(if (rank <= 3) 0xFF0B0F17.toInt() else TEXT)
                            background = rankBadgeBg(rank)
                            setPadding(dp(6), dp(2), dp(6), dp(2))
                        }
                        posterWrap.addView(medal, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            gravity = Gravity.TOP or Gravity.START
                            setMargins(dp(5), dp(5), 0, 0)
                        })
                    }
                    card.addView(posterWrap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, posterH))
                    if (items.firstOrNull() === s) heroPosterRef = img
                    images.load(s.cover, img)

                    val nameTv = TextView(this).apply {
                        text = s.title
                        textSize = titleSp
                        setTextColor(TEXT)
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(dp(3), dp(6), dp(3), 0)
                    }
                    card.addView(nameTv)

                    if (s.badge.isNotBlank()) {
                        val bTv = TextView(this).apply {
                            text = s.badge
                            textSize = badgeSp
                            setTextColor(ACCENT)
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                            setPadding(dp(3), dp(2), dp(3), 0)
                        }
                        card.addView(bTv)
                    }
                    val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    if (c > 0) lp.leftMargin = dp(gapDp)
                    row.addView(card, lp)
                } else {
                    val spacer = View(this)
                    val lp = LinearLayout.LayoutParams(0, 1, 1f)
                    if (c > 0) lp.leftMargin = dp(gapDp)
                    row.addView(spacer, lp)
                }
            }
            container.addView(row)
            i += cols
        }
    }

    private fun renderShelf() {
        contentHost.removeAllViews()
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(18))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(this).apply {
            text = "追剧书架"
            textSize = 20f
            setTextColor(TEXT)
            setTypeface(null, Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val syncBtn = TextView(this).apply {
            text = if (account.isLoggedIn()) "同步云端" else "登录同步"
            textSize = 13f
            setTextColor(0xFF0B0F17.toInt())
            background = pillBg(true)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener {
                if (!account.isLoggedIn()) {
                    switchTab(3)
                } else {
                    Toast.makeText(this@MobileMainActivity, "正在同步红果云端片单与记录…", Toast.LENGTH_SHORT).show()
                    io.execute {
                        val res = runCatching { account.syncNow() }
                        main.post {
                            res.onSuccess { (f, h) ->
                                Toast.makeText(this@MobileMainActivity, "同步完成：收藏 $f 部 · 历史 $h 部", Toast.LENGTH_SHORT).show()
                                if (activeTab == 1) renderShelf()
                            }.onFailure { e ->
                                Toast.makeText(this@MobileMainActivity, "同步失败：${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
        }
        header.addView(syncBtn)
        col.addView(header)

        val shelfCols = TabletLayoutSpec.shelfColumns(availableContentWidthDp())

        // Section 1: Watch History
        col.addView(sectionTitle("最近观看（点击续播）"))
        val hist = store.mergedHistory()
        if (hist.isEmpty()) {
            col.addView(emptyHint("暂无观看记录"))
        } else {
            val cards = hist.take(30).map { h ->
                val frac = if (h.durationMs > 0L) (h.positionMs.toFloat() / h.durationMs.toFloat()).coerceIn(0.04f, 1f) else 0f
                buildShelfRow(
                    title = h.series.title,
                    sub = "看到第 ${h.episodeIndex + 1} 集 · ${formatMs(h.positionMs)}" + if (h.fromCloud) " · 云端" else " · 本机",
                    cover = h.series.cover,
                    progressFraction = frac
                ) { openPlayer(h.series) }
            }
            addResponsiveCardRows(col, cards, shelfCols)
        }

        // Section 2: Favorites
        col.addView(sectionTitle("我的收藏（本机 + 云端）"))
        val favs = store.mergedFavorites()
        if (favs.isEmpty()) {
            col.addView(emptyHint("暂无收藏剧集"))
        } else {
            val cards = favs.map { f ->
                buildShelfRow(
                    title = f.series.title,
                    sub = (f.series.badge.ifBlank { "已收藏" }) + if (f.fromCloud) " · 云端" else " · 本机",
                    cover = f.series.cover
                ) { openPlayer(f.series) }
            }
            addResponsiveCardRows(col, cards, shelfCols)
        }

        scroll.addView(col)
        contentHost.addView(scroll)
    }

    private fun buildShelfRow(title: String, sub: String, cover: String, progressFraction: Float = 0f, onClick: () -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg(10)
            setPadding(dp(8), dp(8), dp(12), dp(8))
            attachPressPhysics(this)
            setOnClickListener { onClick() }
        }
        val img = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
                        outlineProvider = object : android.view.ViewOutlineProvider() {
                            override fun getOutline(v: View, o: android.graphics.Outline) { o.setRoundRect(0, 0, v.width, v.height, dp(10).toFloat()) }
                        }
                        clipToOutline = true
            setBackgroundColor(0xFF1E293B.toInt())
        }
        row.addView(img, LinearLayout.LayoutParams(dp(48), dp(64)))
        images.load(cover, img)

        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        info.addView(TextView(this).apply {
            text = title
            textSize = 15f
            setTextColor(TEXT)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        info.addView(TextView(this).apply {
            text = sub
            textSize = 12f
            setTextColor(MUTED)
            setPadding(0, dp(4), 0, 0)
        })
        if (progressFraction > 0f) {
            val track = FrameLayout(this).apply {
                background = GradientDrawable().apply { cornerRadius = dp(2).toFloat(); setColor(0x33FFFFFF) }
            }
            val fill = View(this).apply {
                background = GradientDrawable().apply { cornerRadius = dp(2).toFloat(); setColor(ACCENT) }
            }
            track.addView(fill, FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT))
            track.post {
                val w = (track.width * progressFraction).toInt().coerceAtLeast(dp(6))
                fill.layoutParams = FrameLayout.LayoutParams(w, ViewGroup.LayoutParams.MATCH_PARENT)
            }
            info.addView(track, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)).apply {
                topMargin = dp(8)
            })
        }
        row.addView(info, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(8)
        row.layoutParams = lp
        return row
    }

    private fun renderSearch() {
        contentHost.removeAllViews()
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(10))
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val input = EditText(this).apply {
            hint = "输入短剧名搜索"
            setHintTextColor(MUTED)
            setTextColor(TEXT)
            textSize = 15f
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = cardBg(10)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val btn = TextView(this).apply {
            text = "搜索"
            textSize = 14f
            setTextColor(0xFF0B0F17.toInt())
            background = pillBg(true)
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        bar.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val blp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        blp.leftMargin = dp(8)
        bar.addView(btn, blp)
        wrap.addView(bar)

        val scroll = ScrollView(this)
        val resultBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(16))
        }
        scroll.addView(resultBox)
        wrap.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        contentHost.addView(wrap)

        fun doSearch(q: String) {
            val kw = q.trim()
            if (kw.isEmpty()) return
            store.recordSearch(kw)
            resultBox.removeAllViews()
            resultBox.addView(buildMobileShimmerGrid(TabletLayoutSpec.posterColumns(availableContentWidthDp()), 2))
            io.execute {
                val res = runCatching { repository.search(kw).items }
                main.post {
                    if (activeTab != 2) return@post
                    resultBox.removeAllViews()
                    res.onSuccess { list ->
                        if (list.isEmpty()) resultBox.addView(emptyHint("未找到相关短剧"))
                        else fillPosterGrid(resultBox, list)
                    }.onFailure { e ->
                        resultBox.addView(emptyHint("搜索失败：${e.message}"))
                    }
                }
            }
        }

        btn.setOnClickListener { doSearch(input.text.toString()) }
        input.setOnEditorActionListener { _, _, _ -> doSearch(input.text.toString()); true }

        // Show recent search history
        val hist = store.getSearchHistory()
        if (hist.isNotEmpty()) {
            resultBox.addView(sectionTitle("搜索历史"))
            hist.forEach { kw ->
                val item = TextView(this).apply {
                    text = "🔍  $kw"
                    textSize = 14f
                    setTextColor(TEXT)
                    background = cardBg(8)
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    setOnClickListener { input.setText(kw); doSearch(kw) }
                }
                val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                lp.topMargin = dp(6)
                resultBox.addView(item, lp)
            }
        }
    }

    private fun renderMine() {
        contentHost.removeAllViews()
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(24))
        }
        col.addView(TextView(this).apply {
            text = "我的 · 账号与设置"
            textSize = 20f
            setTextColor(TEXT)
            setTypeface(null, Typeface.BOLD)
        })

        // 0. Prominent Open-Source Brand & Anti-Resell Card (front and center)
        val brandCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF1A2233.toInt(), 0xFF111723.toInt())
            ).apply {
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1).coerceAtLeast(1), 0x88FF6B4A.toInt())
            }
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        brandCard.addView(TextView(this).apply {
            text = "🎬 果视 GuoTelly · 手机 / 平板通用版 v${BuildConfig.VERSION_NAME}"
            textSize = 16f
            setTextColor(TEXT)
            setTypeface(null, Typeface.BOLD)
        })
        brandCard.addView(TextView(this).apply {
            text = "完全免费开源 · 零广告 · 零视频落盘缓存 · 谨防闲鱼/付费倒卖"
            textSize = 12.5f
            setTextColor(ACCENT)
            setPadding(0, dp(4), 0, dp(6))
        })
        brandCard.addView(TextView(this).apply {
            text = "官方仓库：${TabletLayoutSpec.REPO_URL}"
            textSize = 13f
            setTextColor(0xFF38BDF8.toInt())
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(0, 0, 0, dp(10))
            setOnClickListener { openUrl(TabletLayoutSpec.REPO_URL) }
            setOnLongClickListener { copyRepoUrl(); true }
        })
        val brandActions = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val brandBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        brandBtnRow.addView(actionBtn("⭐ 去 GitHub 点 Star", true) { openUrl(TabletLayoutSpec.REPO_URL) })
        brandBtnRow.addView(actionBtn("📋 复制仓库地址", false) { copyRepoUrl() })
        brandBtnRow.addView(actionBtn("🔄 检查新版本", false) { checkMobileUpdate() })
        brandBtnRow.addView(actionBtn("Codeberg 镜像", false) { openUrl(TabletLayoutSpec.CODEBERG_URL) })
        brandActions.addView(brandBtnRow)
        brandCard.addView(brandActions)
        col.addView(brandCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(12)
        })

        // 1. Account Card
        val accCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg(12)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        val prof = account.profile()
        accCard.addView(TextView(this).apply {
            text = if (prof != null) "已登录红果账号：${prof.nickname}" else "未登录红果账号"
            textSize = 16f
            setTextColor(TEXT)
            setTypeface(null, Typeface.BOLD)
        })
        accCard.addView(TextView(this).apply {
            text = if (prof != null) "UID: ${prof.id} · 收藏与播放进度已开启云端双向同步" else "登录后自动同步红果收藏与观看记录，退出仍保留本机记录"
            textSize = 12f
            setTextColor(MUTED)
            setPadding(0, dp(4), 0, dp(10))
        })

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        if (prof == null) {
            btnRow.addView(actionBtn("短信登录", true) { showSmsLoginDialog() })
            btnRow.addView(actionBtn("扫码登录", false) { showQrLoginDialog() }.apply { (layoutParams as? LinearLayout.LayoutParams)?.leftMargin = dp(8) })
            btnRow.addView(actionBtn("Cookie", false) { showCookieLoginDialog() }.apply { (layoutParams as? LinearLayout.LayoutParams)?.leftMargin = dp(8) })
        } else {
            btnRow.addView(actionBtn("立即同步云端", true) {
                io.execute {
                    val res = runCatching { account.syncNow() }
                    main.post {
                        res.onSuccess { (f, h) -> Toast.makeText(this@MobileMainActivity, "同步成功：收藏 $f 部 · 历史 $h 部", Toast.LENGTH_SHORT).show() }
                            .onFailure { e -> Toast.makeText(this@MobileMainActivity, "同步失败：${e.message}", Toast.LENGTH_SHORT).show() }
                    }
                }
            })
            btnRow.addView(actionBtn("退出登录", false) {
                account.logout()
                Toast.makeText(this, "已退出云账号（本机记录已保留）", Toast.LENGTH_SHORT).show()
                renderMine()
            })
        }
        accCard.addView(btnRow)
        val accLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        accLp.topMargin = dp(12)
        col.addView(accCard, accLp)

        // 2. Storage Guard Card (Anti-Bloat!)
        val diskBytes = images.diskSizeBytes()
        val dataBytes = store.dataSizeBytes()
        val storageCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg(12)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        storageCard.addView(TextView(this).apply {
            text = "空间守护（拒绝 1-2 GB 臃肿）"
            textSize = 15f
            setTextColor(ACCENT)
            setTypeface(null, Typeface.BOLD)
        })
        storageCard.addView(TextView(this).apply {
            text = "视频落盘缓存：0 B（纯内存流式解密）\n封面图磁盘缓存：${formatBytes(diskBytes)} / 24 MB 上限\n本机书架与历史：${formatBytes(dataBytes)}"
            textSize = 13f
            setTextColor(TEXT)
            setPadding(0, dp(6), 0, dp(10))
        })
        storageCard.addView(actionBtn("一键清空封面缓存", false) {
            images.clearCache()
            Toast.makeText(this, "已清空全部封面缓存", Toast.LENGTH_SHORT).show()
            renderMine()
        })
        val stLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        stLp.topMargin = dp(12)
        col.addView(storageCard, stLp)

        // 3. Playback Quality, Danmaku & Living-Room TV Cast Card
        val prefCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg(12)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        prefCard.addView(TextView(this).apply {
            text = "播放偏好 · 弹幕与客厅投屏"
            textSize = 15f
            setTextColor(TEXT)
            setTypeface(null, Typeface.BOLD)
        })
        val qRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, 0)
        }
        qRow.addView(TextView(this).apply {
            text = "画质："
            textSize = 13f
            setTextColor(MUTED)
            setPadding(0, 0, dp(6), 0)
        })
        listOf(480, 720, 1080).forEach { q ->
            qRow.addView(actionBtn("${q}P", store.maxQuality == q) {
                store.maxQuality = q
                renderMine()
            })
        }
        prefCard.addView(qRow)

        val dmRow = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val dmInner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, 0)
        }
        dmInner.addView(actionBtn(if (store.danmakuEnabled) "💬 弹幕：开" else "💬 弹幕：关", store.danmakuEnabled) {
            store.danmakuEnabled = !store.danmakuEnabled
            renderMine()
        })
        val sizeLabels = listOf("小字", "中字", "大字")
        dmInner.addView(actionBtn("字号：${sizeLabels[store.danmakuSizeIndex]}", false) {
            store.danmakuSizeIndex = (store.danmakuSizeIndex + 1) % 3
            renderMine()
        })
        val rowLabels = listOf("2行防遮", "3行适中", "5行密集")
        dmInner.addView(actionBtn("区域：${rowLabels[store.danmakuRowsIndex]}", false) {
            store.danmakuRowsIndex = (store.danmakuRowsIndex + 1) % 3
            renderMine()
        })
        val alphaLabels = listOf("淡", "中", "浓")
        dmInner.addView(actionBtn("透明：${alphaLabels[store.danmakuAlphaIndex]}", false) {
            store.danmakuAlphaIndex = (store.danmakuAlphaIndex + 1) % 3
            renderMine()
        })
        dmRow.addView(dmInner)
        prefCard.addView(dmRow)

        val castRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, 0)
        }
        val tvHostDisplay = store.tvCastHost.ifBlank { "未配置（电视版设置页可见 IP:8991）" }
        castRow.addView(TextView(this).apply {
            text = "📺 客厅果视 TV：$tvHostDisplay"
            textSize = 12.5f
            setTextColor(MUTED)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        castRow.addView(actionBtn("配置电视 IP", false) { showTvCastConfigDialog() })
        prefCard.addView(castRow)

        val pLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        pLp.topMargin = dp(12)
        col.addView(prefCard, pLp)

        // 4. *Telly Living-Room Family Card
        val familyCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg(12)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        familyCard.addView(TextView(this).apply {
            text = "📺 *Telly 客厅大屏开源全家桶（同作者 qaqmin）"
            textSize = 14.5f
            setTextColor(TEXT)
            setTypeface(null, Typeface.BOLD)
        })
        familyCard.addView(TextView(this).apply {
            text = "同一作者出品的无广告开源大屏系列，欢迎去 GitHub 收藏支持："
            textSize = 12f
            setTextColor(MUTED)
            setPadding(0, dp(4), 0, dp(10))
        })
        val famScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val famRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        famRow.addView(actionBtn("B视机 BTelly", false) { openUrl("https://github.com/qaqmin/btelly") })
        famRow.addView(actionBtn("视界频道 LiveTelly", false) { openUrl("https://github.com/qaqmin/livetelly") })
        famRow.addView(actionBtn("抖视 DouTelly", false) { openUrl("https://github.com/qaqmin/doutelly") })
        famRow.addView(actionBtn("贴吧 Lite", false) { openUrl("https://github.com/qaqmin/TiebaLite") })
        famScroll.addView(famRow)
        familyCard.addView(famScroll)
        col.addView(familyCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(12)
        })

        scroll.addView(col)
        contentHost.addView(scroll)
    }

    private fun actionBtn(label: String, primary: Boolean, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 13f
        setTextColor(if (primary) 0xFF0B0F17.toInt() else TEXT)
        background = pillBg(primary)
        setPadding(dp(12), dp(7), dp(12), dp(7))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.rightMargin = dp(8)
        layoutParams = lp
        attachPressPhysics(this)
        setOnClickListener { onClick() }
    }

    private fun checkMobileUpdate() {
        Toast.makeText(this, "正在检查果视手机版更新…", Toast.LENGTH_SHORT).show()
        io.execute {
            val base = "https://github.com/qaqmin/guotelly/releases/latest/download/update.json"
            val candidates = listOf(
                "https://ghfast.top/$base",
                "https://gh.llkk.cc/$base",
                "https://gh-proxy.com/$base",
                base
            )
            var foundJson: org.json.JSONObject? = null
            var usedPrefix = ""
            for (u in candidates) {
                val body = runCatching {
                    val req = okhttp3.Request.Builder().url(u).header("User-Agent", "GuoTelly-Mobile-Updater").build()
                    repository.http.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) resp.body?.string() else null
                    }
                }.getOrNull()
                if (!body.isNullOrBlank() && body.trimStart().startsWith("{")) {
                    foundJson = runCatching { org.json.JSONObject(body) }.getOrNull()
                    if (foundJson != null) {
                        usedPrefix = u.substringBefore("https://github.com/")
                        break
                    }
                }
            }
            main.post {
                if (isFinishing) return@post
                val obj = foundJson
                if (obj == null) {
                    Toast.makeText(this, "检查更新失败，请稍后重试", Toast.LENGTH_SHORT).show()
                    return@post
                }
                val remoteCode = obj.optInt("versionCode", 0)
                val remoteName = obj.optString("versionName", "")
                val tag = obj.optString("tag", "v$remoteName")
                val notes = obj.optString("notes", "已发布新版本")
                if (remoteCode <= BuildConfig.VERSION_CODE) {
                    Toast.makeText(this, "当前已是最新版本 v${BuildConfig.VERSION_NAME}", Toast.LENGTH_SHORT).show()
                } else {
                    val dlRaw = "https://github.com/qaqmin/guotelly/releases/download/$tag/GuoTelly-Mobile-$tag-release.apk"
                    val dlUrl = if (usedPrefix.isNotBlank()) "$usedPrefix$dlRaw" else dlRaw
                    showGlassUpdateDialog(tag, notes, dlUrl)
                }
            }
        }
    }

    private fun showSmsLoginDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(4))
        }
        val phoneEt = EditText(this).apply {
            hint = "手机号（11位）"
            inputType = InputType.TYPE_CLASS_PHONE
        }
        val codeEt = EditText(this).apply {
            hint = "短信验证码"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val sendBtn = Button(this).apply {
            text = "发送验证码"
            setOnClickListener {
                val m = phoneEt.text.toString().trim()
                if (m.length < 11) {
                    Toast.makeText(this@MobileMainActivity, "请输入正确的手机号", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                isEnabled = false
                io.execute {
                    val res = runCatching { account.sendSms(m) }
                    main.post {
                        isEnabled = true
                        res.onSuccess { sent -> Toast.makeText(this@MobileMainActivity, "验证码已发送至 ${sent.maskedMobile}", Toast.LENGTH_SHORT).show() }
                            .onFailure { e -> Toast.makeText(this@MobileMainActivity, "发送失败：${e.message}", Toast.LENGTH_LONG).show() }
                    }
                }
            }
        }
        box.addView(phoneEt)
        box.addView(sendBtn)
        box.addView(codeEt)
        AlertDialog.Builder(this)
            .setTitle("红果手机号登录")
            .setView(box)
            .setPositiveButton("验证并同步") { _, _ ->
                val code = codeEt.text.toString().trim()
                if (code.isEmpty()) return@setPositiveButton
                io.execute {
                    val res = runCatching { account.verifySms(code) }
                    main.post {
                        res.onSuccess { p ->
                            Toast.makeText(this@MobileMainActivity, "欢迎回来，${p.nickname}！已同步云端数据", Toast.LENGTH_LONG).show()
                            if (activeTab == 3) renderMine()
                        }.onFailure { e ->
                            Toast.makeText(this@MobileMainActivity, "登录失败：${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showQrLoginDialog() {
        val img = ImageView(this).apply { setPadding(dp(24), dp(16), dp(24), dp(8)) }
        val statusTv = TextView(this).apply {
            text = "正在获取红果登录二维码…"
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(8), dp(16), dp(12))
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(img, LinearLayout.LayoutParams(dp(220), dp(220)).apply { gravity = Gravity.CENTER_HORIZONTAL })
            addView(statusTv)
        }
        val dlg = AlertDialog.Builder(this)
            .setTitle("红果 App 扫码登录")
            .setView(box)
            .setNegativeButton("取消") { _, _ -> qrPolling = false; account.cancelQr() }
            .setOnDismissListener { qrPolling = false; account.cancelQr() }
            .show()

        qrPolling = true
        io.execute {
            val qrRes = runCatching { account.startQr() }
            main.post {
                qrRes.onSuccess { qr ->
                    img.setImageBitmap(BitmapFactory.decodeByteArray(qr.image, 0, qr.image.size))
                    statusTv.text = "请使用另一台设备的红果 App 扫码确认"
                }.onFailure { e ->
                    statusTv.text = "二维码获取失败：${e.message}"
                    qrPolling = false
                }
            }
            if (qrRes.isFailure) return@execute
            while (qrPolling) {
                Thread.sleep(2000)
                if (!qrPolling) break
                val prof = runCatching { account.pollQr() }.getOrNull()
                if (prof != null) {
                    qrPolling = false
                    main.post {
                        dlg.dismiss()
                        Toast.makeText(this@MobileMainActivity, "扫码登录成功：${prof.nickname}", Toast.LENGTH_LONG).show()
                        if (activeTab == 3) renderMine()
                    }
                    break
                }
            }
        }
    }

    private fun showCookieLoginDialog() {
        val et = EditText(this).apply { hint = "粘贴红果官网 Cookie 请求头" }
        AlertDialog.Builder(this)
            .setTitle("导入 Cookie 登录")
            .setView(et)
            .setPositiveButton("登录并同步") { _, _ ->
                val raw = et.text.toString().trim()
                if (raw.isEmpty()) return@setPositiveButton
                io.execute {
                    val res = runCatching { account.loginWithCookieHeader(raw) }
                    main.post {
                        res.onSuccess { p ->
                            Toast.makeText(this@MobileMainActivity, "已登录：${p.nickname}", Toast.LENGTH_LONG).show()
                            if (activeTab == 3) renderMine()
                        }.onFailure { e ->
                            Toast.makeText(this@MobileMainActivity, "导入失败：${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showGlassUpdateDialog(tag: String, notes: String, dlUrl: String) {
        val dlg = android.app.Dialog(this)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xF618202E.toInt(), 0xFA0D111A.toInt())
            ).apply {
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1).coerceAtLeast(1), OUTLINE)
            }
            setPadding(dp(20), dp(18), dp(20), dp(18))
        }
        panel.addView(TextView(this).apply {
            text = "发现果视手机版 $tag"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
        })
        panel.addView(TextView(this).apply {
            text = notes
            textSize = 13.5f
            setTextColor(MUTED)
            setLineSpacing(dp(4).toFloat(), 1f)
            setPadding(0, dp(10), 0, dp(16))
        })
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        row.addView(actionBtn("稍后再说", false) { dlg.dismiss() })
        row.addView(actionBtn("下载新版 APK", true) {
            dlg.dismiss()
            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(dlUrl)))
        })
        panel.addView(row)
        dlg.setContentView(panel, ViewGroup.LayoutParams(dp(316), ViewGroup.LayoutParams.WRAP_CONTENT))
        dlg.show()
    }

    private fun showDramaDetailSheet(series: Series) {
        val dlg = android.app.Dialog(this)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xF61A2334.toInt(), 0xFA0D111A.toInt())
            ).apply {
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1).coerceAtLeast(1), OUTLINE)
            }
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val poster = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            outlineProvider = object : android.view.ViewOutlineProvider() {
                override fun getOutline(v: View, o: android.graphics.Outline) { o.setRoundRect(0, 0, v.width, v.height, dp(10).toFloat()) }
            }
            clipToOutline = true
            setBackgroundColor(0xFF1E293B.toInt())
        }
        top.addView(poster, LinearLayout.LayoutParams(dp(84), dp(116)))
        images.load(series.cover, poster)

        val meta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        meta.addView(TextView(this).apply {
            text = series.title
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        })
        val subText = listOf(series.badge, series.tags).filter { it.isNotBlank() }.joinToString("  ·  ")
        if (subText.isNotBlank()) {
            meta.addView(TextView(this).apply {
                text = subText
                textSize = 12f
                setTextColor(ACCENT)
                maxLines = 2
                setPadding(0, dp(6), 0, 0)
            })
        }
        val saved = store.progressFor(series.id)
        meta.addView(TextView(this).apply {
            text = if (saved != null) "上次看到第 ${saved.episodeIndex + 1} 集 · ${formatMs(saved.positionMs)}" else "点击立即起播 · 支持上下滑切集"
            textSize = 12f
            setTextColor(MUTED)
            setPadding(0, dp(6), 0, 0)
        })
        top.addView(meta, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        panel.addView(top)

        if (series.description.isNotBlank()) {
            panel.addView(TextView(this).apply {
                text = series.description
                textSize = 13f
                setTextColor(0xFFCBD5E1.toInt())
                maxLines = 4
                ellipsize = TextUtils.TruncateAt.END
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(12), 0, 0)
            })
        }

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(16), 0, 0)
        }
        val isFavInit = store.isFavorite(series.id)
        lateinit var favBtn: TextView
        favBtn = actionBtn(if (isFavInit) "★ 已藏" else "☆ 收藏", false) {
            io.execute {
                val added = account.toggleFavorite(series)
                main.post {
                    favBtn.text = if (added) "★ 已藏" else "☆ 收藏"
                    Toast.makeText(this@MobileMainActivity, if (added) "已收藏并同步" else "已取消收藏", Toast.LENGTH_SHORT).show()
                }
            }
        }
        actions.addView(favBtn)
        actions.addView(actionBtn(if (saved != null) "▶ 继续播放" else "▶ 立即播放", true) {
            dlg.dismiss()
            openPlayer(series)
        })
        panel.addView(actions)
        dlg.setContentView(panel, ViewGroup.LayoutParams(dp(324), ViewGroup.LayoutParams.WRAP_CONTENT))
        dlg.show()
    }

    private fun addResponsiveCardRows(container: LinearLayout, cards: List<View>, cols: Int) {
        if (cols <= 1) {
            cards.forEach { container.addView(it) }
            return
        }
        var i = 0
        while (i < cards.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = cols.toFloat()
            }
            for (c in 0 until cols) {
                val idx = i + c
                if (idx < cards.size) {
                    val card = cards[idx]
                    row.addView(card, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        topMargin = dp(8)
                        if (c > 0) leftMargin = dp(10)
                    })
                } else {
                    row.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f).apply {
                        if (c > 0) leftMargin = dp(10)
                    })
                }
            }
            container.addView(row)
            i += cols
        }
    }

    private fun showTvCastConfigDialog() {
        val et = EditText(this).apply {
            hint = "如 192.168.1.88 或 192.168.1.88:8991"
            setText(store.tvCastHost)
            isSingleLine = true
        }
        AlertDialog.Builder(this)
            .setTitle("配置客厅果视 TV 地址（:8991）")
            .setMessage("打开电视端「设置 → 局域网手机控制台」即可看到局域网 IP，配置后在平板/手机播放页可一键推送续播到电视。")
            .setView(et)
            .setPositiveButton("保存") { _, _ ->
                val raw = et.text?.toString()?.trim().orEmpty()
                if (raw.isEmpty()) {
                    store.tvCastHost = ""
                    Toast.makeText(this, "已清除电视地址", Toast.LENGTH_SHORT).show()
                } else {
                    val norm = TabletLayoutSpec.normalizeTvHost(raw)
                    if (norm == null) {
                        Toast.makeText(this, "地址格式无效，请输入局域网 IP（如 192.168.1.88）", Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                    store.tvCastHost = norm
                    Toast.makeText(this, "已保存电视地址：$norm", Toast.LENGTH_SHORT).show()
                }
                if (activeTab == 3) renderMine()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun maybeShowWelcomeDialog() {
        if (isFinishing || isDestroyed) return
        val ver = BuildConfig.VERSION_NAME
        if (store.welcomeShownVersion == ver) return
        store.welcomeShownVersion = ver

        val dlg = android.app.Dialog(this)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xF81A2334.toInt(), 0xFC0D111A.toInt())
            ).apply {
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1).coerceAtLeast(1), 0x88FF6B4A.toInt())
            }
            setPadding(dp(22), dp(20), dp(22), dp(18))
        }
        panel.addView(TextView(this).apply {
            text = "🎬 欢迎使用果视 GuoTelly v$ver"
            textSize = 17.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT)
        })
        panel.addView(TextView(this).apply {
            text = "本应用为完全免费开源的无广告短剧客户端（手机 / 折叠屏 / 安卓平板通用），请勿从任何渠道付费购买。"
            textSize = 13.5f
            setTextColor(0xFFCBD5E1.toInt())
            setLineSpacing(dp(4).toFloat(), 1f)
            setPadding(0, dp(10), 0, dp(10))
        })
        panel.addView(TextView(this).apply {
            text = "官方开源地址：\n${TabletLayoutSpec.REPO_URL}"
            textSize = 13f
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
            setTextColor(0xFF38BDF8.toInt())
            background = cardBg(10)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnClickListener { openUrl(TabletLayoutSpec.REPO_URL) }
            setOnLongClickListener { copyRepoUrl(); true }
        })
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(16), 0, 0)
        }
        row.addView(actionBtn("⭐ 去点个 Star", false) {
            dlg.dismiss()
            openUrl(TabletLayoutSpec.REPO_URL)
        })
        row.addView(actionBtn("开始看剧", true) { dlg.dismiss() })
        panel.addView(row)
        dlg.setContentView(panel, ViewGroup.LayoutParams(dp(if (isTabletDevice()) 400 else 326), ViewGroup.LayoutParams.WRAP_CONTENT))
        dlg.show()
    }

    private fun openPlayer(series: Series) {
        val intent = Intent(this, MobilePlayerActivity::class.java).apply {
            putExtra("id", series.id)
            putExtra("title", series.title)
            putExtra("cover", series.cover)
            putExtra("description", series.description)
            putExtra("badge", series.badge)
            putExtra("tags", series.tags)
        }
        startActivity(intent)
    }

    private fun sectionTitle(t: String): TextView = TextView(this).apply {
        text = t
        textSize = 14f
        setTextColor(ACCENT)
        setTypeface(null, Typeface.BOLD)
        setPadding(0, dp(14), 0, dp(4))
    }

    private fun emptyHint(t: String): TextView = TextView(this).apply {
        text = t
        textSize = 13f
        setTextColor(MUTED)
        gravity = Gravity.CENTER
        setPadding(0, dp(24), 0, dp(24))
    }

    private fun formatMs(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return "%02d:%02d".format(s / 60, s % 60)
    }

    private fun formatBytes(b: Long): String = when {
        b < 1024 -> "$b B"
        b < 1024 * 1024 -> "%.1f KB".format(b / 1024.0)
        else -> "%.2f MB".format(b / (1024.0 * 1024.0))
    }
}
