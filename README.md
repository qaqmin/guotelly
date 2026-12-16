<p align="center">
  <b>English</b> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.ja.md">日本語</a> | <a href="README.ko.md">한국어</a>
</p>

# <p align="center">GuoTelly · 果视</p>
<p align="center"><strong>Unofficial Hongguo Short Drama Android TV Client | Pure Kotlin · Zero JNI · ~3 MB | Allwinner CedarC Anti-Green-Screen Guard | Always-On :8991 LAN Phone Console | Media3 Streaming CENC-MP4 Decryption</strong></p>
<p align="center">
    <a href="https://github.com/qaqmin/guotelly/releases/latest">
        <img alt="Latest Release" src="https://img.shields.io/github/v/release/qaqmin/guotelly?style=flat&color=blue">
    </a>
    <a href="https://github.com/qaqmin/guotelly/blob/main/LICENSE">
        <img alt="License" src="https://img.shields.io/badge/License-GPL%203.0-green.svg">
    </a>
    <img alt="API" src="https://img.shields.io/badge/API-24%2B-brightgreen">
    <img alt="Zero JNI" src="https://img.shields.io/badge/ABI-Universal%20Zero--JNI-blue">
    <a href="https://codeberg.org/min09577/guotelly">
        <img alt="Codeberg Mirror" src="https://img.shields.io/badge/Mirror-Codeberg-2185D0">
    </a>
</p>

---

> ### 👤 Maintainer's Corner
> Part of the **`*Telly` living-room family** alongside **BTelly**, **LiveTelly**, and **DouTelly**.
> Built for smooth, ad-free short-drama bingeing on real Chinese TV boxes and smart TVs, with full control over decoder workarounds and upstream protocol fixes.
>
> - 📺 **Target devices**: Dangbei DBBOX-A2 (Allwinner H618, 32-bit `armeabi-v7a`, Android 12) & Xiaomi TV / Android TV boxes (Android 7.0+)
> - 🔄 **Mirrors**: Primary on [GitHub (`qaqmin/guotelly`)](https://github.com/qaqmin/guotelly) · Mirror on [Codeberg (`min09577/guotelly`)](https://codeberg.org/min09577/guotelly)

---

## ☕ Optional Sponsorship

This project is maintained in spare time, powered purely by passion. If GuoTelly solves a problem for your living-room TV or saves you tinkering time, a **Star** is already a huge encouragement.

<p align="center">
    <img src="docs/images/sponsor_qr.png" alt="Sponsor QR (Binance · BEP-20)" width="320">
</p>
<p align="center"><i>Binance Wallet QR · USDT · BNB Smart Chain / BEP-20</i></p>

---

## ✨ Why GuoTelly

| Feature | Description |
|------|------|
| ⚡ **Ultra-Light ~3.0 MB APK** | Pure Kotlin + Android Native View + Media3, zero JNI libraries — runs natively on both 32-bit `armeabi-v7a` boxes and 64-bit TVs |
| 🛡️ **Allwinner CedarC Anti-Green-Screen** | Auto-detects `OMX.allwinner.video.decoder.avc` / `c2.allwinner` and prioritizes `c2.android.avc.decoder` software AVC in `AUTO` mode; switchable `AUTO / SOFT / HARD` anytime |
| 📱 **Always-On `:8991` LAN Phone Console** | Open `http://<TV-IP>:8991` on your phone to search dramas, 1-tap push & auto-play any episode, control speed (`0.5x–2.5x`), sleep timer, and decoder mode |
| 🔐 **Streaming CENC-MP4 Decryption** | Custom Media3 `DataSource` performs HTTP Range on-demand decryption in memory with zero full-episode disk writes |
| 🔀 **Dual-Track Source & Hot Config** | Official SSR primary with App API fallback, runtime playback-shape memory, and hot-updatable endpoint config |
| 🎬 **TV-First Binge UX** | Segmented episode picker, auto-next episode & next season, timeline danmaku, local resume history, and optional cloud account sync |
| 📦 **Dedicated V1+V2 Signing & OTA** | Independent RSA-4096 keystore with SHA-256 + certificate verification and mainland-China mirror OTA updates |

---

## 📱 LAN Console API (`:8991`)

| Endpoint | Method | Description |
|------|------|------|
| `/` | `GET` | Mobile-friendly dark web UI (search, 1-tap push to TV, playback/speed/sleep/decoder controls) |
| `/api/status` · `/api/now_playing` | `GET` | Live JSON status (app version, device, CedarC flag, decoder mode, current drama/episode/position/duration, speed, sleep timer) |
| `/api/search?q=<keyword>` | `GET` | Live drama search returning JSON results |
| `/api/play` | `POST` | `{"bookId":"...", "title":"...", "episode":1}` — opens and auto-plays directly on TV |
| `/api/control` | `POST` | `{"action":"toggle_pause\|next\|prev\|seek\|speed\|sleep_timer\|decoder_mode", ...}` |

---

## 🔨 Build from Source

```bash
git clone https://github.com/qaqmin/guotelly.git
cd guotelly
./gradlew :core:test :app:assembleRelease
```

## 📄 License & Attribution

Licensed under **GPL-3.0-only**. See [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md) for full third-party attributions (`fyworld/hongguoTV`, `N3urda/hongguoTV`, `drpys`).

> **⚠️ Disclaimer:** Unofficial third-party client for personal learning and technical research only. Not affiliated with Hongguo Short Drama or its operators.

## Mobile Lite Edition (`:mobile` · `com.guotelly.mobile`)

Built in the same monorepo sharing `:core` with the TV Edition (can be installed side-by-side):

- **Ultra-lightweight (~2.50 MB APK)**: Native Android Views + Media3 with zero bloatware SDKs, eliminating the 1-2 GB storage footprint of official clients.
- **Cloud Account Sync**: Supports **SMS / QR / session import** Hongguo login with bidirectional **Favorites & Watch History** sync (local records are preserved on logout).
- **Storage Guard**: `0 B` video disk cache (pure in-memory CENC-MP4 streaming decryption) and a hard `24 MB` LRU cap on cover art cache with one-tap purge.
- **Portrait Short-Drama Player**: Swipe up/down to switch episodes, episode drawer, `0.75x-2.0x` playback speed, and `480P/720P/1080P` quality cap.
