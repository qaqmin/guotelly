// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.tv

import android.content.Context
import android.content.SharedPreferences
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.util.Log
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector

/**
 * Hardware decoder resilience layer inherited from LiveTelly / BTelly real-device testing.
 *
 * Specifically guards Allwinner H616/H618 CedarC TV boxes (e.g., Dangbei DBBOX-A2, sun50iw9p1,
 * armeabi-v7a) whose OMX.allwinner.video.decoder.avc outputs solid green YUV frames on certain
 * multi-slice H.264 streams while still reporting STATE_READY. In AUTO mode, Allwinner CedarC
 * devices prioritize Google software AVC (c2.android.avc.decoder / OMX.google.h264.decoder)
 * while keeping HEVC hardware decode + fallback active.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
object GuoTellyDecoderGuard {
    private const val TAG = "GuoTellyDecoder"
    private const val PREF_NAME = "guotelly-decoder-v1"
    private const val KEY_MODE = "decoder_mode"

    enum class Mode(val id: String, val label: String) {
        AUTO("auto", "自动防绿屏"),
        SOFT("soft", "强制软解"),
        HARD("hard", "优先硬解");

        companion object {
            fun fromId(raw: String?): Mode =
                entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: AUTO
        }
    }

    private var prefs: SharedPreferences? = null

    @Volatile
    var mode: Mode = Mode.AUTO
        private set

    val hasAllwinnerHwAvc: Boolean by lazy {
        runCatching {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos.any { info ->
                !info.isEncoder && (
                    info.name.contains("OMX.allwinner.video.decoder.avc", ignoreCase = true) ||
                    info.name.contains("c2.allwinner", ignoreCase = true)
                )
            }
        }.getOrDefault(false)
    }

    fun init(context: Context) {
        if (prefs != null) return
        val store = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs = store
        mode = Mode.fromId(store.getString(KEY_MODE, Mode.AUTO.id))
        Log.i(
            TAG,
            "Init GuoTellyDecoderGuard device=${Build.MANUFACTURER}/${Build.MODEL} " +
                "abi=${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()} " +
                "allwinnerCedarC=$hasAllwinnerHwAvc mode=${mode.id}"
        )
    }

    fun setMode(newMode: Mode) {
        mode = newMode
        prefs?.edit()?.putString(KEY_MODE, newMode.id)?.apply()
        Log.i(TAG, "Decoder mode updated to ${newMode.id} (${newMode.label})")
    }

    fun modeLabel(): String = when {
        mode == Mode.AUTO && hasAllwinnerHwAvc -> "自动(全志软解AVC)"
        else -> mode.label
    }

    fun isSoftwareCodec(info: MediaCodecInfo): Boolean {
        val n = info.name.lowercase()
        return n.startsWith("c2.android.") || n.startsWith("omx.google.") || n.contains(".sw.")
    }

    fun buildRenderersFactory(context: Context): DefaultRenderersFactory {
        val selector = MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val defaults = MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder
            )
            if (!mimeType.startsWith("video/") || defaults.size <= 1) {
                return@MediaCodecSelector defaults
            }
            val preferSoftware = when (mode) {
                Mode.SOFT -> true
                Mode.HARD -> false
                Mode.AUTO -> hasAllwinnerHwAvc && mimeType.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true)
            }
            if (!preferSoftware) {
                defaults
            } else {
                val (sw, hw) = defaults.partition { isSoftwareCodec(it) }
                if (sw.isNotEmpty()) sw + hw else defaults
            }
        }
        return DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setMediaCodecSelector(selector)
    }
}
