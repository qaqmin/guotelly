# Changelog

All notable changes to **GuoTelly (果视)** are documented in this file.

## v1.0.1 (2026-12-17)

### Added & Improved
- **Direct Auto-Play & Episode Jump via LAN Console (`:8991`)**: `POST /api/play` with `episode` now jumps straight into playback on TV without stopping at the detail screen.
- **Expanded `:8991` Remote Controls**: Added playback speed (`0.5x–2.5x`), sleep timer (`0 / 15 / 30 / 60m`), and relative seek (`seek` / `deltaMs`) to both the mobile web UI and `/api/control`; exposed `sleepTimer` & `sleepActive` in `/api/status` and `/api/now_playing`.
- **4-Language Documentation**: Added `README.md` (English), `README.zh-CN.md`, `README.ja.md`, `README.ko.md`, and `CHANGELOG.md` aligned with the `*Telly` / `TiebaLite` repository format.

## v1.0.0 (2026-12-17)

### Initial Release
- **Pure Kotlin Zero-JNI Android TV Client (`com.guotelly.tv`)**: Lightweight ~3.0 MB native APK compatible with 32-bit `armeabi-v7a` TV boxes (e.g., Dangbei DBBOX-A2) and 64-bit Android TV / Xiaomi TV (Android 7.0+ / API 24+).
- **Allwinner CedarC / TV Box Decoder Guard (`GuoTellyDecoderGuard`)**: Auto-detects Allwinner H616/H618 CedarC hardware AVC decoders and prioritizes Google software AVC (`c2.android.avc.decoder`) in `AUTO` mode to prevent multi-slice H.264 green-screen, with `AUTO / SOFT / HARD` switching in TV playback settings and LAN console.
- **Always-On `:8991` LAN Web Console (`GuoTellyLanConsole`)**: Mobile-friendly web UI and REST API (`/api/status`, `/api/now_playing`, `/api/search`, `/api/play`, `/api/control`) with main-thread-safe ExoPlayer state inspection.
- **Dual-Track Hongguo Engine (`:core`)**: Official web SSR primary + App API fallback, Spade-A CENC-MP4 streaming memory decryption, danmaku, cloud account sync, hot-updatable playback config, and 108 JVM unit tests.
- **Dedicated RSA-4096 Signing & Domestic OTA Mirrors**: Independent V1+V2 signing key and GitHub/Codeberg release channels.
