// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.mobile

import android.content.Context
import com.hongguotv.core.AccountCredentials
import com.hongguotv.core.CloudAccountClient
import com.hongguotv.core.CloudFavorite
import com.hongguotv.core.CloudProfile
import com.hongguotv.core.CloudProgress
import com.hongguotv.core.PhoneLogin
import com.hongguotv.core.Series
import com.hongguotv.core.WebLogin
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class MobileWatchItem(
    val series: Series,
    val episodeId: String,
    val episodeIndex: Int,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
    val fromCloud: Boolean = false
)

data class MobileFavItem(
    val series: Series,
    val savedAt: Long,
    val fromCloud: Boolean = false
)

class MobileStore(context: Context) {
    private val appCtx = context.applicationContext
    private val prefs = appCtx.getSharedPreferences("guotelly-mobile-v1", Context.MODE_PRIVATE)
    private val dataFile = File(appCtx.filesDir, "mobile-library.json")

    var maxQuality: Int
        get() = prefs.getInt("max_quality", 1080)
        set(v) { prefs.edit().putInt("max_quality", v).apply() }

    var playbackSpeed: Float
        get() = prefs.getFloat("playback_speed", 1.0f)
        set(v) { prefs.edit().putFloat("playback_speed", v).apply() }

    var danmakuEnabled: Boolean
        get() = prefs.getBoolean("danmaku_enabled", true)
        set(v) { prefs.edit().putBoolean("danmaku_enabled", v).apply() }

    var danmakuSizeIndex: Int
        get() = prefs.getInt("danmaku_size_idx", 1).coerceIn(0, 2)
        set(v) { prefs.edit().putInt("danmaku_size_idx", v.coerceIn(0, 2)).apply() }

    var danmakuRowsIndex: Int
        get() = prefs.getInt("danmaku_rows_idx", 1).coerceIn(0, 2)
        set(v) { prefs.edit().putInt("danmaku_rows_idx", v.coerceIn(0, 2)).apply() }

    var danmakuAlphaIndex: Int
        get() = prefs.getInt("danmaku_alpha_idx", 1).coerceIn(0, 2)
        set(v) { prefs.edit().putInt("danmaku_alpha_idx", v.coerceIn(0, 2)).apply() }

    var tvCastHost: String
        get() = prefs.getString("tv_cast_host", "") ?: ""
        set(v) { prefs.edit().putString("tv_cast_host", v.trim()).apply() }

    var welcomeShownVersion: String
        get() = prefs.getString("welcome_shown_ver", "") ?: ""
        set(v) { prefs.edit().putString("welcome_shown_ver", v).apply() }

    private val localFavorites = LinkedHashMap<String, MobileFavItem>()
    private val cloudFavorites = LinkedHashMap<String, MobileFavItem>()
    private val localHistory = LinkedHashMap<String, MobileWatchItem>()
    private val cloudHistory = LinkedHashMap<String, MobileWatchItem>()
    private val searchHistory = ArrayList<String>()

    init {
        load()
    }

    @Synchronized
    fun reload() { load() }

    @Synchronized
    private fun load() {
        localFavorites.clear(); cloudFavorites.clear(); localHistory.clear(); cloudHistory.clear()
        if (!dataFile.isFile) return
        runCatching {
            val root = JSONObject(dataFile.readText())
            parseFavs(root.optJSONArray("localFavorites"), false, localFavorites)
            parseFavs(root.optJSONArray("cloudFavorites"), true, cloudFavorites)
            parseHist(root.optJSONArray("localHistory"), false, localHistory)
            parseHist(root.optJSONArray("cloudHistory"), true, cloudHistory)
            searchHistory.clear()
            val sh = root.optJSONArray("searchHistory")
            if (sh != null) {
                for (i in 0 until sh.length()) {
                    val q = sh.optString(i).trim()
                    if (q.isNotEmpty()) searchHistory.add(q)
                }
            }
        }
    }

    @Synchronized
    private fun persist() {
        runCatching {
            val root = JSONObject()
            root.put("localFavorites", encodeFavs(localFavorites.values))
            root.put("cloudFavorites", encodeFavs(cloudFavorites.values))
            root.put("localHistory", encodeHist(localHistory.values))
            root.put("cloudHistory", encodeHist(cloudHistory.values))
            val sh = JSONArray()
            searchHistory.take(20).forEach { sh.put(it) }
            root.put("searchHistory", sh)
            val tmp = File(appCtx.filesDir, "mobile-library.json.tmp")
            tmp.writeText(root.toString())
            tmp.renameTo(dataFile)
        }
    }

    @Synchronized fun isFavorite(seriesId: String): Boolean =
        localFavorites.containsKey(seriesId) || cloudFavorites.containsKey(seriesId)

    @Synchronized fun setLocalFavorite(series: Series, add: Boolean) {
        if (add) {
            localFavorites[series.id] = MobileFavItem(series, System.currentTimeMillis(), false)
        } else {
            localFavorites.remove(series.id)
            cloudFavorites.remove(series.id)
        }
        persist()
    }

    @Synchronized fun mergedFavorites(): List<MobileFavItem> {
        val merged = LinkedHashMap<String, MobileFavItem>()
        for ((k, v) in cloudFavorites) merged[k] = v
        for ((k, v) in localFavorites) {
            val existing = merged[k]
            if (existing == null || v.savedAt > existing.savedAt) merged[k] = v
        }
        return merged.values.sortedByDescending { it.savedAt }
    }

    @Synchronized fun saveLocalProgress(item: MobileWatchItem) {
        localHistory[item.series.id] = item
        if (localHistory.size > 200) {
            val oldest = localHistory.values.minByOrNull { it.updatedAt }
            if (oldest != null) localHistory.remove(oldest.series.id)
        }
        persist()
    }

    @Synchronized fun progressFor(seriesId: String): MobileWatchItem? {
        val loc = localHistory[seriesId]
        val cld = cloudHistory[seriesId]
        return when {
            loc == null -> cld
            cld == null -> loc
            loc.updatedAt >= cld.updatedAt -> loc
            else -> cld
        }
    }

    @Synchronized fun mergedHistory(): List<MobileWatchItem> {
        val merged = LinkedHashMap<String, MobileWatchItem>()
        for ((k, v) in cloudHistory) merged[k] = v
        for ((k, v) in localHistory) {
            val existing = merged[k]
            if (existing == null || v.updatedAt >= existing.updatedAt) merged[k] = v
        }
        return merged.values.sortedByDescending { it.updatedAt }
    }

    @Synchronized fun replaceCloudData(favs: List<CloudFavorite>, hist: List<CloudProgress>) {
        cloudFavorites.clear()
        for (f in favs) {
            cloudFavorites[f.series.id] = MobileFavItem(f.series, f.collectedAt, fromCloud = true)
        }
        cloudHistory.clear()
        for (h in hist) {
            cloudHistory[h.series.id] = MobileWatchItem(
                series = h.series,
                episodeId = h.episodeId,
                episodeIndex = h.episodeIndex,
                positionMs = h.position,
                durationMs = h.duration,
                updatedAt = h.updatedAt,
                fromCloud = true
            )
        }
        persist()
    }

    @Synchronized fun clearCloudDataOnly() {
        cloudFavorites.clear()
        cloudHistory.clear()
        persist()
    }

    @Synchronized fun recordSearch(q: String) {
        val clean = q.trim()
        if (clean.isEmpty()) return
        searchHistory.remove(clean)
        searchHistory.add(0, clean)
        while (searchHistory.size > 16) searchHistory.removeAt(searchHistory.lastIndex)
        persist()
    }

    @Synchronized fun getSearchHistory(): List<String> = searchHistory.toList()

    fun saveCredentials(creds: AccountCredentials?, profile: CloudProfile?) {
        prefs.edit().apply {
            if (creds == null) {
                remove("cloud_creds")
                remove("cloud_uid")
                remove("cloud_nick")
            } else {
                putString("cloud_creds", creds.toJson())
                if (profile != null) {
                    putString("cloud_uid", profile.id)
                    putString("cloud_nick", profile.nickname)
                }
            }
        }.apply()
    }

    fun loadCredentials(): AccountCredentials? =
        prefs.getString("cloud_creds", null)?.let { runCatching { AccountCredentials.fromJson(it) }.getOrNull() }

    fun loadProfile(): CloudProfile? {
        val id = prefs.getString("cloud_uid", null) ?: return null
        val nick = prefs.getString("cloud_nick", null) ?: return null
        return CloudProfile(id, nick)
    }

    fun dataSizeBytes(): Long = if (dataFile.isFile) dataFile.length() else 0L

    private fun parseFavs(arr: JSONArray?, cloud: Boolean, dest: MutableMap<String, MobileFavItem>) {
        dest.clear()
        if (arr == null) return
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val s = decodeSeries(o) ?: continue
            dest[s.id] = MobileFavItem(s, o.optLong("savedAt", 0L), cloud)
        }
    }

    private fun parseHist(arr: JSONArray?, cloud: Boolean, dest: MutableMap<String, MobileWatchItem>) {
        dest.clear()
        if (arr == null) return
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val s = decodeSeries(o) ?: continue
            dest[s.id] = MobileWatchItem(
                series = s,
                episodeId = o.optString("episodeId", ""),
                episodeIndex = o.optInt("episodeIndex", 0),
                positionMs = o.optLong("positionMs", 0L),
                durationMs = o.optLong("durationMs", 0L),
                updatedAt = o.optLong("updatedAt", 0L),
                fromCloud = cloud
            )
        }
    }

    private fun encodeFavs(items: Collection<MobileFavItem>): JSONArray = JSONArray().apply {
        for (it in items) {
            put(encodeSeries(it.series).put("savedAt", it.savedAt))
        }
    }

    private fun encodeHist(items: Collection<MobileWatchItem>): JSONArray = JSONArray().apply {
        for (it in items) {
            put(
                encodeSeries(it.series)
                    .put("episodeId", it.episodeId)
                    .put("episodeIndex", it.episodeIndex)
                    .put("positionMs", it.positionMs)
                    .put("durationMs", it.durationMs)
                    .put("updatedAt", it.updatedAt)
            )
        }
    }

    private fun encodeSeries(s: Series): JSONObject = JSONObject()
        .put("id", s.id)
        .put("title", s.title)
        .put("cover", s.cover)
        .put("description", s.description)
        .put("badge", s.badge)
        .put("tags", s.tags)

    private fun decodeSeries(o: JSONObject): Series? {
        val id = o.optString("id", "").trim()
        if (id.isEmpty()) return null
        return Series(
            id = id,
            title = o.optString("title", id),
            cover = o.optString("cover", ""),
            description = o.optString("description", ""),
            badge = o.optString("badge", ""),
            tags = o.optString("tags", "")
        )
    }
}

class MobileAccountManager(private val http: OkHttpClient, private val store: MobileStore) {
    val client = CloudAccountClient(http)
    private var phoneLogin: PhoneLogin? = null
    private var webLogin: WebLogin? = null

    fun isLoggedIn(): Boolean = store.loadCredentials() != null
    fun profile(): CloudProfile? = store.loadProfile()

    fun sendSms(mobile: String): PhoneLogin.Sent {
        val pl = PhoneLogin(http).also { phoneLogin = it }
        return pl.send(mobile)
    }

    fun verifySms(code: String): CloudProfile {
        val pl = phoneLogin ?: throw IllegalStateException("请先获取验证码")
        val creds = pl.verify(code)
        return completeLogin(creds)
    }

    fun startQr(): WebLogin.Qr {
        webLogin?.cancel()
        val wl = WebLogin(http).also { webLogin = it }
        return wl.qr()
    }

    fun pollQr(): CloudProfile? {
        val wl = webLogin ?: return null
        if (!wl.poll()) return null
        val creds = wl.credentials()
        return completeLogin(creds)
    }

    fun cancelQr() {
        webLogin?.cancel()
        webLogin = null
    }

    fun loginWithCookieHeader(cookieHeader: String): CloudProfile {
        val creds = AccountCredentials(cookieHeader.trim())
        return completeLogin(creds)
    }

    private fun completeLogin(creds: AccountCredentials): CloudProfile {
        val prof = client.profile(creds)
        store.saveCredentials(creds, prof)
        syncNow(creds)
        return prof
    }

    fun syncNow(overrideCreds: AccountCredentials? = null): Pair<Int, Int> {
        val creds = overrideCreds ?: store.loadCredentials() ?: throw IllegalStateException("未登录账号")
        val favs = runCatching { client.favorites(creds) }.getOrDefault(emptyList())
        val hist = runCatching { client.history(creds) }.getOrDefault(emptyList())
        store.replaceCloudData(favs, hist)
        return favs.size to hist.size
    }

    fun toggleFavorite(series: Series): Boolean {
        val add = !store.isFavorite(series.id)
        store.setLocalFavorite(series, add)
        val creds = store.loadCredentials()
        if (creds != null) {
            runCatching { client.setFavorite(creds, series.id, add) }
        }
        return add
    }

    fun uploadProgressAsync(item: MobileWatchItem, episodeCount: Int) {
        val creds = store.loadCredentials() ?: return
        runCatching {
            val cp = CloudProgress(
                series = item.series,
                episodeId = item.episodeId,
                episodeIndex = item.episodeIndex,
                position = item.positionMs,
                duration = item.durationMs,
                updatedAt = item.updatedAt
            )
            client.upload(creds, cp, episodeCount)
        }
    }

    fun logout() {
        webLogin?.cancel()
        store.saveCredentials(null, null)
        store.clearCloudDataOnly()
    }
}
