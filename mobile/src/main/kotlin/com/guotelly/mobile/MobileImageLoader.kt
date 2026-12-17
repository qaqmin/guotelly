// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.mobile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Executors

class MobileImageLoader(context: Context, private val http: OkHttpClient) {
    companion object {
        const val MAX_DISK_BYTES = 24L * 1024 * 1024 // Hard 24 MB cap
    }

    private val diskDir = File(context.cacheDir, "covers").apply { mkdirs() }
    private val main = Handler(Looper.getMainLooper())
    private val pool = Executors.newFixedThreadPool(4)
    private val mem = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }
    var onBitmapApplied: ((ImageView, Bitmap) -> Unit)? = null

    fun load(url: String, target: ImageView) {
        target.tag = url
        if (url.isBlank()) {
            target.setImageBitmap(null)
            return
        }
        mem.get(url)?.let {
            target.setImageBitmap(it)
            onBitmapApplied?.invoke(target, it)
            return
        }
        target.setImageBitmap(null)
        pool.execute {
            val bmp = fetchBitmap(url) ?: return@execute
            mem.put(url, bmp)
            main.post {
                if (target.tag == url) {
                    target.setImageBitmap(bmp)
                    target.alpha = 0f
                    target.animate().alpha(1f).setDuration(220L).setInterpolator(android.view.animation.DecelerateInterpolator(1.8f)).start()
                    onBitmapApplied?.invoke(target, bmp)
                }
            }
        }
    }

    private fun fetchBitmap(url: String): Bitmap? {
        val file = File(diskDir, sha1(url) + ".img")
        if (file.isFile && file.length() > 0) {
            file.setLastModified(System.currentTimeMillis())
            decodeScaled(file.readBytes())?.let { return it }
        }
        return runCatching {
            val req = Request.Builder().url(url).build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                if (bytes.isEmpty()) return null
                file.writeBytes(bytes)
                trimDiskCacheIfNeeded()
                decodeScaled(bytes)
            }
        }.getOrNull()
    }

    private fun decodeScaled(bytes: ByteArray): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        var sample = 1
        while (opts.outWidth / sample > 480 || opts.outHeight / sample > 640) sample *= 2
        val dec = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, dec)
    }

    private fun trimDiskCacheIfNeeded() {
        val files = diskDir.listFiles() ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_DISK_BYTES) return
        val sorted = files.sortedBy { it.lastModified() }
        for (f in sorted) {
            if (total <= MAX_DISK_BYTES * 3 / 4) break
            val len = f.length()
            if (f.delete()) total -= len
        }
    }

    fun diskSizeBytes(): Long = diskDir.listFiles()?.sumOf { it.length() } ?: 0L

    fun clearCache() {
        mem.evictAll()
        diskDir.listFiles()?.forEach { it.delete() }
    }

    fun shutdown() {
        pool.shutdownNow()
    }

    private fun sha1(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
}
