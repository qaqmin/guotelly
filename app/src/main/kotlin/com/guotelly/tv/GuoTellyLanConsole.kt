// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.tv

import android.os.Build
import android.util.Log
import com.hongguotv.core.ContentRepository
import com.hongguotv.core.Series
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lightweight always-on LAN HTTP console on port 8991 (following DouTelly :8990 / LiveTelly :8989).
 * Lets a phone on the same Wi-Fi search Hongguo dramas, push a drama/episode to TV,
 * toggle playback/decoder/sleep timer, and inspect /api/status & /api/now_playing.
 */
class GuoTellyLanConsole(
    private val repository: ContentRepository,
    private val statusProvider: () -> JSONObject,
    private val onPlaySeries: (Series, Int) -> Unit,
    private val onControl: (String, JSONObject) -> Boolean,
    private val port: Int = DEFAULT_PORT
) {
    companion object {
        const val DEFAULT_PORT = 8991
        private const val TAG = "GuoTellyLan"

        @Volatile private var cachedLanIp: String = ""
        @Volatile private var cachedLanIpAt: Long = 0L

        fun lanIp(): String {
            val now = System.currentTimeMillis()
            val prev = cachedLanIp
            if (prev.isNotEmpty() && now - cachedLanIpAt < 60_000L) return prev
            val found = runCatching {
                val ifaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
                while (ifaces.hasMoreElements()) {
                    val iface = ifaces.nextElement()
                    if (!iface.isUp || iface.isLoopback) continue
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            return addr.hostAddress ?: continue
                        }
                    }
                }
                "127.0.0.1"
            }.getOrDefault("127.0.0.1")
            if (found != "127.0.0.1") { cachedLanIp = found; cachedLanIpAt = now }
            return found
        }
    }

    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private val pool = Executors.newCachedThreadPool()

    fun url(): String = "http://${lanIp()}:$port"

    fun start() {
        if (!running.compareAndSet(false, true)) return
        pool.execute {
            try {
                val ss = ServerSocket(port)
                serverSocket = ss
                Log.i(TAG, "GuoTelly LAN console listening on ${url()}")
                while (running.get()) {
                    val client = try {
                        ss.accept()
                    } catch (_: Throwable) {
                        break
                    }
                    pool.execute { handleClient(client) }
                }
            } catch (e: Throwable) {
                Log.w(TAG, "LAN console failed to bind port $port: ${e.message}")
            }
        }
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        runCatching { serverSocket?.close() }
        serverSocket = null
        pool.shutdownNow()
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 10_000
            val input = BufferedInputStream(s.getInputStream())
            val output = s.getOutputStream()

            val headerBytes = ByteArrayOutputStream()
            var prev3 = 0; var prev2 = 0; var prev1 = 0
            while (headerBytes.size() < 32 * 1024) {
                val b = input.read()
                if (b == -1) return
                headerBytes.write(b)
                if (prev3 == 13 && prev2 == 10 && prev1 == 13 && b == 10) break
                prev3 = prev2; prev2 = prev1; prev1 = b
            }
            val headerText = headerBytes.toString("UTF-8")
            val lines = headerText.split("\r\n")
            if (lines.isEmpty()) return
            val parts = lines[0].split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val rawTarget = parts[1]
            val qIdx = rawTarget.indexOf('?')
            val path = if (qIdx >= 0) rawTarget.substring(0, qIdx) else rawTarget
            val query = if (qIdx >= 0) rawTarget.substring(qIdx + 1) else ""

            var contentLength = 0
            for (i in 1 until lines.size) {
                val line = lines[i]
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                }
            }
            val bodyBytes = if (contentLength in 1..262_144) {
                val buf = ByteArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val n = input.read(buf, read, contentLength - read)
                    if (n <= 0) break
                    read += n
                }
                buf.copyOf(read)
            } else ByteArray(0)
            val bodyText = String(bodyBytes, StandardCharsets.UTF_8)

            try { when {
                method == "OPTIONS" -> send(output, 204, "text/plain", ByteArray(0))
                method == "GET" && (path == "/" || path == "/index.html") ->
                    send(output, 200, "text/html; charset=utf-8", renderHtml().toByteArray(StandardCharsets.UTF_8))
                method == "GET" && (path == "/api/status" || path == "/api/now_playing") -> {
                    val payload = statusProvider().apply {
                        put("app", "GuoTelly")
                        put("version", BuildConfig.VERSION_NAME)
                        put("packageName", BuildConfig.APPLICATION_ID)
                        put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
                        put("abi", Build.SUPPORTED_ABIS.firstOrNull().orEmpty())
                        put("allwinnerCedarC", GuoTellyDecoderGuard.hasAllwinnerHwAvc)
                        put("decoderMode", GuoTellyDecoderGuard.mode.id)
                        put("decoderLabel", GuoTellyDecoderGuard.modeLabel())
                        put("consoleUrl", url())
                    }
                    sendJson(output, 200, payload)
                }
                method == "GET" && path == "/api/search" -> {
                    val q = parseQueryParam(query, "q").trim()
                    if (q.isEmpty()) {
                        sendJson(output, 400, JSONObject().put("ok", false).put("error", "missing q"))
                        return
                    }
                    val result = runCatching {
                        val list = repository.searchEnhanced(q).items
                        val arr = JSONArray()
                        for (item in list.take(30)) {
                            arr.put(
                                JSONObject()
                                    .put("bookId", item.id)
                                    .put("title", item.title)
                                    .put("badge", item.badge)
                                    .put("tags", item.tags)
                                    .put("cover", item.cover)
                                    .put("description", item.description)
                            )
                        }
                        JSONObject().put("ok", true).put("query", q).put("count", arr.length()).put("items", arr)
                    }.getOrElse { e ->
                        JSONObject().put("ok", false).put("error", e.message ?: "search failed")
                    }
                    sendJson(output, if (result.optBoolean("ok")) 200 else 502, result)
                }
                method == "POST" && path == "/api/play" -> {
                    val req = runCatching { JSONObject(bodyText) }.getOrNull()
                    val bookId = req?.optString("bookId", "")?.trim().orEmpty()
                    val title = req?.optString("title", "")?.trim().orEmpty()
                    val episode = when {
                        req == null -> 1
                        req.has("episode") -> req.optInt("episode", 1).coerceAtLeast(1)
                        req.has("episodeIndex") -> (req.optInt("episodeIndex", 0) + 1).coerceAtLeast(1)
                        else -> 1
                    }
                    if (bookId.isEmpty()) {
                        sendJson(output, 400, JSONObject().put("ok", false).put("error", "missing bookId"))
                        return
                    }
                    val series = Series(
                        id = bookId,
                        title = title.ifEmpty { bookId },
                        cover = req?.optString("cover", "").orEmpty(),
                        description = req?.optString("description", "").orEmpty(),
                        badge = req?.optString("badge", "").orEmpty(),
                        tags = req?.optString("tags", "").orEmpty()
                    )
                    onPlaySeries(series, episode)
                    sendJson(output, 200, JSONObject().put("ok", true).put("bookId", bookId).put("episode", episode))
                }
                method == "POST" && path == "/api/control" -> {
                    val req = runCatching { JSONObject(bodyText) }.getOrNull() ?: JSONObject()
                    val action = req.optString("action", "").trim()
                    if (action.isEmpty()) {
                        sendJson(output, 400, JSONObject().put("ok", false).put("error", "missing action"))
                        return
                    }
                    val ok = onControl(action, req)
                    sendJson(output, if (ok) 200 else 400, JSONObject().put("ok", ok).put("action", action))
                }
                else -> sendJson(output, 404, JSONObject().put("ok", false).put("error", "not found"))
            } } catch (e: Throwable) { Log.w(TAG, "HTTP handler error: ${e.message}"); runCatching { sendJson(output, 500, JSONObject().put("ok", false).put("error", e.message ?: "internal error")) } }
        }
    }

    private fun parseQueryParam(query: String, key: String): String {
        for (pair in query.split("&")) {
            val idx = pair.indexOf('=')
            if (idx > 0 && pair.substring(0, idx) == key) {
                return runCatching { URLDecoder.decode(pair.substring(idx + 1), "UTF-8") }.getOrDefault("")
            }
        }
        return ""
    }

    private fun sendJson(output: OutputStream, status: Int, json: JSONObject) {
        send(output, status, "application/json; charset=utf-8", json.toString().toByteArray(StandardCharsets.UTF_8))
    }

    private fun send(output: OutputStream, status: Int, contentType: String, body: ByteArray) {
        val reason = when (status) {
            200 -> "OK"
            204 -> "No Content"
            400 -> "Bad Request"
            404 -> "Not Found"
            else -> "Error"
        }
        val headers = buildString {
            append("HTTP/1.1 ").append(status).append(" ").append(reason).append("\r\n")
            append("Content-Type: ").append(contentType).append("\r\n")
            append("Content-Length: ").append(body.size).append("\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Access-Control-Allow-Headers: Content-Type\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(headers.toByteArray(StandardCharsets.UTF_8))
        if (body.isNotEmpty()) output.write(body)
        output.flush()
    }

    private fun renderHtml(): String = """
<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1"/>
<title>果视 GuoTelly 控制台</title>
<style>
body{margin:0;background:#0f172a;color:#f8fafc;font-family:-apple-system,system-ui,sans-serif;padding:16px}
.card{background:#1e293b;border-radius:12px;padding:14px;margin-bottom:12px}
h1{font-size:18px;margin:0 0 8px}
.row{display:flex;gap:8px;flex-wrap:wrap;margin-top:8px}
input{flex:1;min-width:160px;padding:10px;border-radius:8px;border:1px solid #334155;background:#0f172a;color:#fff;font-size:15px}
button{padding:10px 14px;border-radius:8px;border:0;background:#38bdf8;color:#0f172a;font-weight:600;cursor:pointer}
button.sec{background:#334155;color:#f8fafc}
.item{display:flex;justify-content:space-between;align-items:center;padding:10px 0;border-bottom:1px solid #334155}
.meta{font-size:12px;color:#94a3b8}
</style>
</head>
<body>
<div class="card">
  <h1>果视 GuoTelly 电视控制台</h1>
  <div id="status" class="meta">正在连接电视...</div>
  <div class="row">
    <button class="sec" onclick="ctrl('prev')">上一集</button>
    <button onclick="ctrl('toggle_pause')">播放/暂停</button>
    <button class="sec" onclick="ctrl('next')">下一集</button>
    <button class="sec" onclick="cycleSpeed()">倍速</button>
    <button class="sec" onclick="cycleSleep()">定时</button>
    <button class="sec" onclick="cycleDecoder()">解码</button>
  </div>
</div>
<div class="card">
  <div class="row">
    <input id="q" placeholder="输入短剧名搜索并推送到电视" onkeydown="if(event.key==='Enter')doSearch()"/>
    <button onclick="doSearch()">搜剧</button>
  </div>
  <div id="results" style="margin-top:10px"></div>
</div>
<script>
let curDecoder = 'auto', curSpeed = 1.0, curSleepIdx = 0;
const speeds = [1.0, 1.25, 1.5, 2.0, 0.75];
const sleeps = [0, 15, 30, 60];
async function refresh(){
  try{
    const r = await fetch('/api/status'); const d = await r.json();
    curDecoder = d.decoderMode || 'auto';
    curSpeed = d.speed || 1.0;
    const np = d.seriesTitle ? (d.seriesTitle + ' 第' + (d.episodeIndex + 1) + '/' + (d.episodeTotal||'?') + '集') : '待机中';
    document.getElementById('status').textContent = np + ' · ' + curSpeed + 'x · 定时:' + (d.sleepTimer||'关') + ' · 解码:' + d.decoderLabel;
  }catch(e){}
}
function cycleSpeed(){
  const idx = speeds.findIndex(v => Math.abs(v - curSpeed) < 0.05);
  ctrl('speed', {speed: speeds[(idx + 1) % speeds.length]});
}
function cycleSleep(){
  curSleepIdx = (curSleepIdx + 1) % sleeps.length;
  ctrl('sleep_timer', {minutes: sleeps[curSleepIdx]});
}
async function ctrl(action, extra){
  await fetch('/api/control',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(Object.assign({action}, extra||{}))});
  setTimeout(refresh, 300);
}
function cycleDecoder(){
  const order = ['auto','soft','hard'];
  const next = order[(order.indexOf(curDecoder)+1)%order.length];
  ctrl('decoder_mode', {mode: next});
}
async function doSearch(){
  const q = document.getElementById('q').value.trim(); if(!q) return;
  const el = document.getElementById('results'); el.textContent = '搜索中...';
  const r = await fetch('/api/search?q=' + encodeURIComponent(q)); const d = await r.json();
  if(!d.ok || !d.items.length){ el.textContent = '未找到相关短剧'; return; }
  window._items = d.items;
  el.innerHTML = d.items.map(function(it, idx){
    var meta = (it.badge || it.tags || "短剧");
    return "<div class=\"item\"><div><div>" + it.title + "</div><div class=\"meta\">" + meta + "</div></div><button onclick=\"pushPlay(" + idx + ")\">推送播放</button></div>";
  }).join("");
}
async function pushPlay(idx){
  var it = window._items[idx]; if(!it) return;
  await fetch('/api/play',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({bookId:it.bookId,title:it.title,badge:it.badge,cover:it.cover,tags:it.tags,description:it.description,episode:1})});
  setTimeout(refresh, 500);
}
refresh(); setInterval(refresh, 4000);
</script>
</body>
</html>
""".trimIndent()
}
