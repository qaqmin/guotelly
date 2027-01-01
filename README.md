<p align="center">
  <b>English</b> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.ja.md">日本語</a> | <a href="README.ko.md">한국어</a>
</p>

# <p align="center">GuoTelly · 果视</p>
<p align="center"><strong>Unofficial Hongguo Short Drama Client for Android TV & Mobile Lite | Pure Kotlin · Zero JNI · ~2.9 MB / ~2.5 MB | Obsidian Cinema & Coral-Gold Design | Bidirectional Cloud Sync | Always-On :8991 LAN Console | Live In-App OTA</strong></p>
<p align="center">
    <a href="https://github.com/qaqmin/guotelly/releases/latest">
        <img alt="Latest Release" src="https://img.shields.io/github/v/release/qaqmin/guotelly?style=flat&color=blue">
    </a>
    <a href="https://github.com/qaqmin/guotelly/actions/workflows/android-ci.yml">
        <img alt="Android CI" src="https://github.com/qaqmin/guotelly/actions/workflows/android-ci.yml/badge.svg">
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
> Part of the **`*Telly` living-room & mobile family** alongside **BTelly**, **LiveTelly**, and **DouTelly**.
> Built as a synchronized **TV + Mobile Lite** monorepo (iPadOS ↔ iOS parity): ad-free short-drama bingeing, unified Obsidian-Coral visual craft, full cloud account sync, and zero bloatware.
>
> - 📺 **TV Edition (`com.guotelly.tv`, ~2.88 MB)**: Built for Android TV boxes & smart TVs (Android 7.0+, 32-bit `armeabi-v7a` & 64-bit), with Allwinner CedarC anti-green-screen guard and one-click in-app OTA.
> - 📱 **Mobile & Tablet Universal Edition (`com.guotelly.mobile`, ~2.6 MB)**: Built in the same monorepo sharing `:core`, adapts seamlessly across phones, foldables, and Android tablets (Left Navigation Rail, 3–7 column grids, landscape dual-pane cinema player with sidebar episodes/comments, Canvas danmaku, PiP, screen lock & one-tap TV cast), `0 B` video disk cache, `24 MB` cover LRU cap.
> - 🔄 **Mirrors**: Primary on [GitHub (`qaqmin/guotelly`)](https://github.com/qaqmin/guotelly) · Mirror on [Codeberg (`min09577/guotelly`)](https://codeberg.org/min09577/guotelly)

---

## ☕ Optional Sponsorship

This project is maintained in spare time, powered purely by passion. If GuoTelly solves a problem for your living-room TV or phone, a **Star** is already a huge encouragement.

<p align="center">
    <img src="docs/images/sponsor_qr.png" alt="Sponsor QR (Binance · BEP-20)" width="320">
</p>
<p align="center"><i>Binance Wallet QR · USDT · BNB Smart Chain / BEP-20</i></p>

---

## ✨ Why GuoTelly

| Feature | Description |
|------|------|
| 🎨 **Obsidian Cinema & Coral-Gold Craft** | Synchronized TV & Mobile visual language: whisper-thin specular glass hairlines, Apple tvOS dual-curve spring focus physics, iOS press springs, breathing shimmer skeletons, and `420ms` dynamic poster ambient glow |
| ⚡ **Ultra-Light Zero-JNI APKs** | Pure Kotlin + Native Views + Media3 (`~2.88 MB` TV / `~2.51 MB` Mobile) — zero ad/bloat SDKs, runs natively on 32-bit & 64-bit devices |
| ☁️ **Hongguo Cloud Account Sync** | QR / SMS / session login with instant real-time UI refresh and full paginated bidirectional **Favorites & Watch History** sync (local records preserved on logout) |
| 🎬 **Flagship Dual-Platform Playback** | TV: `DPAD_UP`/`DOWN` direct episode switch, floating frosted-glass switch capsule, slide-in Episode Panel & fluid HUD; Mobile: vertical swipe episode switch, double-tap spring play/pause, long-press `2.0x` boost & dark glass episode grid |
| 🛡️ **Allwinner CedarC Anti-Green-Screen** | Auto-detects `OMX.allwinner` / `c2.allwinner` and prioritizes `c2.android.avc.decoder` in `AUTO` mode; switchable `AUTO / SOFT / HARD` anytime |
| 🧹 **Mobile Storage Guard (`0 B` Video Cache)** | In-memory streaming CENC-MP4 decryption with zero full-episode disk writes and a hard `24 MB` LRU cap on cover art with one-tap purge |
| 📱 **Always-On `:8991` LAN Phone Console** | Open `http://<TV-IP>:8991` on your phone to search dramas, 1-tap push & auto-play on TV, control speed (`0.5x–2.5x`), sleep timer, and decoder mode |
| 📦 **One-Click In-App OTA & Verification** | Dedicated RSA-4096 signing key with live `update.json` OTA manifest (mainland-China mirror fallback) and public `SHA256SUMS.txt` download verification |

---

## 🆕 Recent Updates

See [CHANGELOG.md](CHANGELOG.md) for the complete history.

### 🆕 v2.0.0 (2027-01-02) — Universal Android Tablet & Foldable Edition, Dual-Pane Cinema Player, Danmaku & Comments, PiP & TV Cast
- **Android Tablet & Foldable Adaptive UI**: Single APK now adapts across phones, foldables, and Android tablets — Left Navigation Rail on wide screens, 3–7 column poster grids, 2-column Shelf, multi-window split-screen, and seamless rotation.
- **Tablet Landscape Dual-Pane Cinema Player**: Left 9:16 ambient video pane + right collapsible dark-glass sidebar (**Episodes | Danmaku & Comments | Synopsis**), plus family-friendly screen lock (`🔒`), Picture-in-Picture (`小窗`) auto-next, hardware keyboard shortcuts, and one-tap **「📺 Cast to GuoTelly TV (:8991)」**.
- **Mobile & Tablet Danmaku + Click-to-Seek Comments**: Powered by `:core`'s full signed `DanmakuRepository` with customizable size/rows/opacity and clickable timestamp comments.
- **Prominent Open-Source Branding**: Clear `github.com/qaqmin/guotelly` repo cards on the tablet rail, top of 「我的」, and a one-time first-launch anti-resell welcome dialog.

### 🆕 v1.9.0 (2026-12-18) — Specular Button Hairlines, Active Episode Highlight & Symmetric 6×6 TV Settings
- **TV Specular Hairlines & Active Episode Ring**: Added subtle specular hairlines to all unfocused TV buttons & Settings rows, plus a Coral-Gold border + bold highlight on the active episode tile.
- **Symmetric 6×6 TV Settings + Live `:8991` LAN Row**: Added **「局域网手机控制台 · http://<TV-IP>:8991」** to the right Settings column for direct LAN discovery and 6×6 visual symmetry.
- **Mobile Lite Parity**: Aligned unfocused Mobile pills with specular hairlines and added GitHub / Codeberg repo shortcuts in「我的」.

### 🆕 v1.8.0 (2026-12-18) — TV Poster Progress Bars & Staggered Reveal, Mobile Glass Detail Sheet & Edge Gestures
- **TV Poster Watch-Progress Bars & Cascade Reveal**: Added `4dp` Coral-Gold continue-watching bars along the bottom of watched TV posters and `22ms`-staggered cascade entrance animations.
- **Mobile Obsidian-Glass Detail & Update Sheets**: Long-press any Mobile poster card for a dark obsidian-glass Drama Detail sheet (synopsis, resume status, cloud favorite toggle, play CTA), and upgraded the Mobile update dialog to dark obsidian glass.
- **Mobile Player Edge Brightness & Volume Gestures**: Left-edge vertical drag adjusts screen brightness (`☀ XX%`), right-edge adjusts media volume (`🔊 XX%`), with center vertical swipe preserved for episode switching.
- **Real-Device Verified**: Installed in-place and verified on Dangbei DBBOX-A2 (`v1.8.0`, 0 crashes) + Mobile Lite verified on Android emulator (`0` crashes).

### 🆕 v1.7.0 (2026-12-18) — Unified Floating Glass OSD, Swipe-to-Seek, Mobile Ranking Medals & OTA Checker
- **Unified Floating Glass Player OSD (TV & Mobile)**: Routed playback speed, danmaku toggle, sleep timer, and decoder switches to the top-right frosted obsidian-glass capsule (`●`) instead of legacy system Toasts.
- **Mobile Horizontal Swipe-to-Seek**: Drag horizontally on the portrait player for a live frosted seek preview capsule (`⏩ 01:24 / 02:10  (+15s)`) that commits smoothly on release.
- **Mobile Ranking Medals & Continue-Watching Bars**: Added TV-matching gold/silver/bronze `TOP 1/2/3` corner badges to Mobile Hot Ranking, `3dp` Coral-Gold watch progress bars on Shelf history rows, spring press physics on all cards, and shimmer skeletons on Search.
- **Mobile In-App Update Checker & View-Stack Fix**: Added one-tap「检查新版本」in「我的」with mainland mirror fallback, and fixed duplicate view stacking on Mobile re-renders.

### 🆕 v1.6.0 (2026-12-17) — Synchronized TV & Mobile Lite Ecosystem Polish
- **Unified Shimmer Skeleton Loading**: Replaced plain loading text on TV Home/Rank/Search, TV Detail Hero, and Mobile Home with breathing obsidian-glass skeleton cards.
- **Unified Dynamic Poster Ambient Glow**: Extended TV's `420ms` `TransitionDrawable` poster ambient backdrop glow to Mobile Home's featured `#1` poster.
- **Mobile Player Obsidian-Coral Parity**: Rebuilt `MobilePlayerActivity` with soft cinema gradient scrims, Coral-Gold (`#FF6B4A`) progress & highlights, floating top-right `● 第 X 集 / 共 Y 集` frosted switch capsule (`1.8s` auto-fade), `200ms` slide/fade HUD with `3.8s` auto-hide, double-tap spring play/pause badge, frosted `2.0x` boost pill, and dark obsidian-glass episode grid picker.
- **Detail Alignment**: Added Coral-Gold dot styling to TV's episode capsule, unified Mobile card borders to specular white (`0x1FFFFFFF`), and fixed Mobile Home mode pill switching.

### 🆕 v1.5.0 (2026-12-17) — Dynamic Poster Ambient Glow, Switch Capsule & Live OTA
- **Apple TV+ Dynamic Poster Ambient Glow**: Samples each drama's Detail Hero poster (<1ms) into a low-luminance cinema tint and crossfades (`420ms`) the Detail backdrop.
- **Floating Frosted-Glass Episode Switch Capsule**: Top-right `● 第 X 集 / 共 Y 集` capsule slides in on episode switches and auto-fades after `1.8s`.
- **Glassified TV Search Screen**: Rebuilt the A–Z keyboard column as an obsidian-glass card with Coral-Gold Search CTA.
- **Live One-Click In-App OTA**: Published schema-1 `update.json` alongside release APKs for direct one-click upgrades inside TV **Settings → 版本与更新**.

### 🆕 v1.4.0 (2026-12-17) — Apple tvOS / iOS Fluid Motion Physics
- Added dual-curve tvOS spring focus physics (`235ms` `OvershootInterpolator(1.45f)` + `-2dp` float + `16dp` elevation / `175ms` settle), `220–240ms` async poster crossfade, fluid slide/fade Player HUD, Control-Center right-to-left slide-in `EpisodePanel`, and Mobile Lite iOS spring press physics + `200ms` tab crossfade.

### 🆕 v1.3.0 (2026-12-17) — Flagship TV Detail Hero & Unified Mobile Theme
- Rebuilt TV Detail Hero into a `18dp` obsidian-glass showcase (`144×204dp` rounded `CENTER_CROP` poster, Coral-Gold `▶` CTA, Related Seasons polish) and aligned Mobile Lite to the exact Obsidian Cinema & Coral-Gold palette.

### 🆕 v1.2.0 (2026-12-17) — BTelly-Grade TV Visual Overhaul & Ranking Medals
- Upgraded TV chrome to obsidian-glass pills, `TOP 1/2/3` gold/silver/bronze ranking medals, fixed duplicate heat tags, cleaned Settings/About repo links, and updated OTA asset matcher for `GuoTelly-TV-v*.apk`.

### 🆕 v1.1.0 (2026-12-17) — Full Paginated Cloud History Sync & Instant Login Refresh
- Fixed single-page cloud history truncation with full paginated fetch (`hasMore`/`nextOffset`), wired instant reactive UI refresh on QR/SMS login without switching tabs, and added direct `DPAD_UP`/`DPAD_DOWN` episode switching.

### 🆕 v1.0.x (2026-12-16) — Foundation & Mobile Lite Launch
- Initial monorepo (`:core`, `:app`, `:mobile`), Allwinner CedarC anti-green-screen guard, `:8991` LAN Phone Console, streaming CENC-MP4 decryption, and Mobile Lite (`~2.5 MB`, `0 B` video disk cache).

---

## 📦 Release Assets Explained

Each release includes four public files:
- `GuoTelly-TV-v*.apk` — Android TV Edition (`com.guotelly.tv`)
- `GuoTelly-Mobile-v*.apk` — Mobile Lite Edition (`com.guotelly.mobile`)
- `SHA256SUMS.txt` — Public SHA-256 checksums of the APKs for download integrity verification (contains no keys or secrets)
- `update.json` — Public OTA version manifest read by TV **Settings → 版本与更新** for one-click updates (contains only version number, APK filename, size, public SHA-256, and release notes)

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
./gradlew :core:test :app:assembleRelease :mobile:assembleRelease
```

## 📺 `*Telly` Living-Room TV Family

| Project | Platform | Description |
| :--- | :--- | :--- |
| **[BTelly (B视机)](https://github.com/qaqmin/btelly)** | Android TV / Car | Third-party Bilibili TV client with dual cores, danmaku & sponsor-skip |
| **[LiveTelly (视界频道)](https://github.com/qaqmin/livetelly)** | Android TV | Lightweight TV live channels + CNTV/public-domain cinema VOD |
| **[DouTelly (抖视)](https://github.com/qaqmin/doutelly)** | Android TV | Native Douyin big-screen client with Media3 & 60fps danmaku |
| **GuoTelly (果视)** *(this repo)* | Android TV & Mobile | Zero-JNI Hongguo short-drama client with cloud sync & LAN console |

## 📄 License & Attribution

Licensed under **GPL-3.0-only**. See [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md) for full third-party attributions (`fyworld/hongguoTV`, `N3urda/hongguoTV`, `drpys`).

> **⚠️ Disclaimer:** Unofficial third-party client for personal learning and technical research only. Not affiliated with Hongguo Short Drama or its operators.
