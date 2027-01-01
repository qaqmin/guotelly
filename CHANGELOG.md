# Changelog

## [v2.0.0] - 2027-01-02

### Universal Phone / Foldable / Android Tablet Edition: Dual-Pane Cinema Player, Danmaku & Episode Comments, PiP & TV Cast
- **Responsive Android Tablet & Foldable UI (`TabletLayoutSpec.kt`, `MobileMainActivity.kt`)**:
  - Unlocked orientation and enabled multi-window split-screen (`resizeableActivity="true"`) + seamless rotation without restarting playback.
  - Auto-switches to a spacious Left Navigation Rail (`果视 Pad`) on tablets (`sw600dp+`) and wide landscape screens, dynamically scaling poster grids from 3 columns (phone) up to 7 columns (large tablet) and 2-column Shelf cards.
- **Tablet Dual-Pane Cinema Player (`MobilePlayerActivity.kt`)**:
  - Landscape tablets open an iPadOS-inspired dual-pane theater: left 9:16 ambient video viewport + right collapsible dark-glass sidebar with **「选集 | 弹幕/热评 | 简介」** tabs.
  - Added family-friendly anti-misclick screen lock (`🔒`), Android Picture-in-Picture (`小窗`) with auto-next continuation, hardware keyboard shortcuts (`Space`, `↑/↓`, `←/→`, `D`, `L`, `S`), and one-tap **「📺 投电视」** casting to `GuoTelly TV (:8991)`.
- **Mobile & Tablet Danmaku + Episode Comments (`MobileDanmakuOverlay.kt`)**:
  - Connected `:core`'s full signed `DanmakuRepository` into the mobile/tablet player with a lightweight viewport-aware Canvas scrolling danmaku layer (size, rows, opacity customizable in-player and in Settings) plus clickable timestamped episode comments.
- **Prominent Open-Source Branding & Anti-Resell Protection**:
  - Added a permanent open-source badge on the tablet rail / home header, a top-of-page Coral-Gold repository card in 「我的」 (`github.com/qaqmin/guotelly`), and a one-time welcome card on first launch.

## [v1.9.0] - 2026-12-18

### Real-Device Pixel Audit Polish: Specular Button Hairlines, Active Episode Highlight & Symmetric 6×6 TV Settings
- **TV Specular Hairlines & Active Episode Coral-Gold Ring (`MainActivity.kt`)**:
  - Added whisper-thin specular hairlines (`TvStyle.outline`) to all unfocused TV buttons and Settings rows so secondary actions (「收藏」「完整简介」) and episode tiles stand out cleanly against obsidian-glass cards.
  - Upgraded the active episode tile with a crisp Coral-Gold (`#FF6B4A`) border and bold Coral-Gold typography plus spring focus lift.
- **Symmetric 6×6 TV Settings & Direct `:8991` LAN Console Row (`MainActivity.kt`)**:
  - Added a 6th right-column row **「局域网手机控制台 · http://<TV-IP>:8991」** displaying the TV's live LAN URL, balancing both Settings columns (`6 × 6`) into pixel-perfect symmetry.
- **Mobile Lite Specular Pill Hairlines & Repository Links (`MobileMainActivity.kt`)**:
  - Aligned unfocused Mobile pills with specular `OUTLINE` hairline borders and added direct GitHub & Codeberg repository links in「我的」.

## [v1.8.0] - 2026-12-18

### TV Poster Progress Bars & Staggered Reveal, Mobile Obsidian-Glass Detail/Update Sheets & Edge Brightness/Volume Gestures
- **TV Continue-Watching Poster Progress Bars & Cascade Reveal (`TvStyle.kt`, `MainActivity.kt`)**:
  - Overlaid sleek `4dp` Coral-Gold (`#FF6B4A`) progress bars at the bottom of poster artwork for watched dramas across TV grids, matching Mobile Shelf progress bars.
  - Added Apple tvOS staggered cascade entrance (`22ms` per card, `220ms` ease-out) for first-screen catalog cards.
- **Mobile Obsidian-Glass Drama Detail Sheet & Update Dialog (`MobileMainActivity.kt`)**:
  - Long-press any poster card on Mobile to open a dark obsidian-glass Drama Detail sheet with rounded poster, synopsis, watch-resume status,「▶ 立即播放 / 继续播放」Coral-Gold CTA, and cloud-synced「★ 已藏 / ☆ 收藏」toggle.
  - Upgraded the Mobile in-app update dialog from default system `AlertDialog` to a dark obsidian-glass card matching the app's unified theme.
- **Mobile Player Edge Brightness & Volume Gestures (`MobilePlayerActivity.kt`)**:
  - Slide up/down on the left edge (`<22%`) for screen brightness (`☀ XX%`) and right edge (`>78%`) for media volume (`🔊 XX%`) with frosted center feedback, while keeping center vertical swipe for episode switching and horizontal drag for seeking.
- **Real-Device TV Box Acceptance**:
  - Installed in-place and verified live on Dangbei DBBOX-A2 (`100.103.146.22:5555`, `versionCode=10800`, 0 crashes) alongside Mobile Lite verification on cloud emulator (`0` crashes).

## [v1.7.0] - 2026-12-18

### Unified Floating Glass OSD, Mobile Swipe-to-Seek, Ranking Medals, Watch Progress Bars & Mobile OTA Checker
- **Unified tvOS / iOS Floating Glass Player OSD (`TvStyle.kt`, `MainActivity.kt`, `MobilePlayerActivity.kt`)**:
  - Replaced legacy grey Android `Toast` popups during playback (danmaku toggle, speed change, sleep timer, decoder strategy switch) with the top-right frosted obsidian-glass capsule featuring a Coral-Gold glowing dot (`●`).
- **Mobile Player Horizontal Swipe-to-Seek (`MobilePlayerActivity.kt`)**:
  - Dragging horizontally on the portrait player previews the target timestamp and delta (`⏩ 01:24 / 02:10  (+15s)`) in a frosted center capsule and commits on release.
- **Mobile Ranking Medals (`TOP 1/2/3`) & Continue-Watching Progress Bars (`MobileMainActivity.kt`)**:
  - Brought TV's exact Gold / Silver / Bronze `TOP 1/2/3` & `#4+` corner badges to Mobile「热播榜」.
  - Added sleek `3dp` Coral-Gold progress bars on Mobile「追剧书架」history rows, spring press physics across all cards/buttons, and shimmer skeleton loading on Mobile Search.
- **Mobile Lite In-App OTA Update Checker & View-Stacking Fix (`MobileMainActivity.kt`)**:
  - Added「检查新版本」in「我的」with mainland-China mirror fallback (`ghfast.top` → `gh.llkk.cc` → `gh-proxy.com` → `github.com`) and direct APK download dialog.
  - Fixed view-stacking on Mobile screen re-renders when toggling quality, clearing cache, syncing shelf, or logging out.

## [v1.6.0] - 2026-12-17

### Synchronized TV & Mobile Lite Ecosystem Polish (iPadOS ↔ iOS Parity)
- **Unified Shimmer Skeleton Loading (TV & Mobile)**:
  - Replaced plain loading text on TV Home/Rank/Search and Mobile Home with obsidian-glass breathing shimmer skeleton grids, plus a sleek Hero Skeleton Card on TV Detail loading.
- **Unified Dynamic Poster Ambient Glow (TV & Mobile)**:
  - Added `onBitmapApplied` hook to `MobileImageLoader` and wired the same `420ms` `TransitionDrawable` poster ambient backdrop glow from TV `v1.5.0` onto Mobile Home's featured #1 poster.
- **Mobile Player Obsidian-Coral Parity (`MobilePlayerActivity.kt`)**:
  - Upgraded Mobile Player from flat black bars and legacy blue button to soft cinema gradient scrims, Coral-Gold (`#FF6B4A`) accents, specular hairline glass pills, floating top-right `● 第 X 集 / 共 Y 集` switch capsule (`1.8s` auto-fade), fluid `200ms` slide/fade HUD with `3.8s` auto-hide, double-tap spring center play/pause badge, frosted `2.0x` boost pill, and dark obsidian-glass episode grid picker.
- **Specular Hairline Cards (`MobileMainActivity.kt`)**:
  - Aligned Mobile card borders to whisper-thin specular white (`0x1FFFFFFF`), matching TV `TvStyle.outline`, and fixed mode pill switching to cleanly replace grid content.
- **Dual-Module Release**:
  - Both `:app` (TV) and `:mobile` (Mobile Lite) bumped in lockstep to `v1.6.0` (`versionCode=10600`).

## [v1.5.0] - 2026-12-17

### Dynamic Poster Ambient Glow, Episode Switch Capsule, Glass TV Search & Live One-Click OTA
- **Apple TV+ Dynamic Poster Ambient Glow (`TvStyle.kt` + `ArtworkLoader.kt` + `MainActivity.kt`)**:
  - Samples the dominant vibrant hue from each drama's Detail Hero poster bitmap (`12x12` grid, <1ms) into a low-luminance cinema tint and smoothly crossfades (`420ms` `TransitionDrawable`) the Detail screen's top ambient backdrop.
- **Floating Obsidian-Glass Episode Switch Capsule (`MainActivity.kt`)**:
  - Added a top-right floating frosted-glass capsule (`● 第 X 集 / 共 Y 集`) that slides in smoothly (`200ms`) on episode switches (`DPAD_UP`/`DPAD_DOWN`) and auto-fades out after `1.8s` without obstructing playback.
- **Glassified TV Search Screen (`MainActivity.kt`)**:
  - Upgraded the TV Search A–Z keyboard column to an obsidian-glass panel with Coral-Gold primary Search button and spring focus animation.
- **Live One-Click In-App OTA Updates (`update.json` + Mainland Mirror Fallback)**:
  - Published schema-1 `update.json` alongside release APKs so TV Settings → 「版本与更新」 now supports direct one-click OTA checking, mainland mirror download, and SHA-256 verified installation.

## [v1.4.0] - 2026-12-17

### Apple tvOS & iOS Motion Craft, Specular Dark Glass & Fluid Transitions
- **Dual-Curve tvOS Spring Focus Physics (`TvStyle.kt`)**:
  - Replaced linear focus snaps with tactile `235ms` `OvershootInterpolator(1.45f)` focus-in (`1.052x` scale + `-2dp` upward float + `16dp` elevation shadow) and `175ms` `DecelerateInterpolator(2.0f)` focus-out settle.
  - Refined resting cards to whisper-thin translucent specular hairlines (`rgba(255,255,255,0.12)`) and `14dp` corners for an unboxed floating cinema look.
- **Smooth Async Poster Crossfade (TV & Mobile)**:
  - Upgraded `ArtworkLoader` and `MobileImageLoader` to crossfade newly arrived disk/network covers smoothly over `220–240ms` while keeping memory-cache hits instant.
- **Fluid Player HUD, Slide-In Episode Drawer & Screen Reveals**:
  - Upgraded TV Player HUD (`showHud` / `hidePlaybackOverlay`) to smooth slide + opacity transitions (`220ms` in / `180ms` out).
  - Added Control-Center style right-to-left slide-in entrance (`240ms`) on `EpisodePanel` and calm `reveal()` fade-rise entrances on the Detail Hero Card and Settings panels.
- **iOS Touch Spring Physics & Frosted Active Tab Pill (Mobile Lite)**:
  - Added tactile `ACTION_DOWN` (`0.96x`) -> `ACTION_UP` (`OvershootInterpolator` rebound) press physics, `200ms` tab crossfade transitions, and a frosted Coral-Gold active pill indicator on Mobile Lite's bottom navigation bar.

## [v1.3.0] - 2026-12-17

### Flagship TV Detail Hero & Unified Mobile Obsidian Cinema Theme
- **TV Drama Detail Hero & Related Seasons Upgrade**:
  - Rebuilt the TV Detail header (`showDetail`) as an obsidian-glass Hero Card (`18dp` rounded gradient card with hairline border) featuring an enlarged `144×204dp` full-bleed `CENTER_CROP` rounded poster (`12dp` corners + `10dp` elevation).
  - Styled the primary playback CTA (`▶  立即观看` / `▶  继续第 N 集` / `▶  重新观看`) as a signature Coral-Gold (`#FF6B4A`) capsule button with white focus border and `1.045x` spring scale.
  - Upgraded the Related Seasons row (`appendRelatedRow`) to `CENTER_CROP` rounded posters with `TvStyle.card` and `TvStyle.animateFocus`.
- **Mobile Lite Unified Obsidian Cinema & Coral-Gold Theme**:
  - Aligned `MobileMainActivity` with TV's Obsidian Cinema palette (`#090C12` canvas, `#141B26` cards, `#FF6B4A` coral-gold accent, `#242F42` hairline dividers).
  - Added `10dp` rounded poster clipping (`clipToOutline = true`) across Mobile Lite drama cards and a hairline top divider on the bottom navigation bar.

## [v1.2.0] - 2026-12-17

### Cinema Craft, Visual Polish & Automated Dual-Platform QA
- **Ranking & Comic Card Deduplication + Top-20 Medals**:
  - Fixed duplicate heat badge rendering (`7436万热度   7436万热度`) caught during live DBBOX-A2 UI inspection.
  - Added floating **TOP 1 / TOP 2 / TOP 3** (Gold / Silver / Bronze) and `#4`–`#20` obsidian glass rank badges on Ranking poster cards.
- **Full-Bleed Rounded Cinema Posters & Global Focus Zoom**:
  - Added `TvStyle.clipRounded()` (`10dp` rounded corners) and switched both Home shelves and Catalog/Ranking/Search/Favorites/History poster grids from `FIT_CENTER` to `CENTER_CROP` so posters fill frames cleanly with zero pillarboxes.
  - Enabled `TvStyle.animateFocus()` (`1.045x` spring focus zoom + `12dp` elevation shadow) across all grid cards and Settings rows.
- **Floating Obsidian-Glass Episode Drawer & Cinema Player HUD**:
  - Rebuilt `EpisodePanel` as a floating `18dp` rounded obsidian-glass side drawer with hairline border, coral-gold active indicator, glowing focus ring, and smooth focus scale.
  - Upgraded Player HUD bottom overlay to a smoother 3-stop cinema vignette and unified Theme filter chips + Settings group cards to the obsidian-glass visual system.
- **Top Bar Overflow Guard & OTA Auto-Updater Fix**:
  - Capped `topAccountPill` width (`168dp` + ellipsis) so long account nicknames never crowd navigation tabs.
  - Updated `AppUpdate.parse()` APK filename regex to accept `GuoTelly-TV-v*.apk` / `GuoTelly-Mobile-v*.apk` and renamed fallback download export to `GuoTelly-TV-<version>.apk`.

## [v1.1.0] - 2026-12-17

### Added & Improved (Real-Device Verified on Dangbei DBBOX-A2)
- **Full Paginated Cloud History Sync**:
  - Upgraded `CloudAccountClient.history()` to paginate up to 4 pages (200 items) via `cursor`/`offset`/`has_more`.
  - Relaxed `parseProgress()` to accept `vid`, `item_id`, and `episode_id` and keep watched series even when `vid` is empty instead of silently dropping them.
  - Batched `multi-detail/v1/` metadata requests into chunks of 20 IDs so large watch histories never fail or truncate; raised TV cloud history cap from 50 to 200.
- **Instant Real-Time Login Status Refresh**:
  - Added `updateAccountBadges()` wired into `cloudAccount.onHistoryChanged` so scanning QR / SMS login updates both the Settings account row (`红果账号 · 昵称`) and the top navigation bar live Account Pill (`● 昵称`) instantaneously without switching tabs, and refreshes Favorites / History tabs live.
- **BTelly-Grade Living-Room Cinema Visual Polish**:
  - Upgraded `TvStyle` to a deep obsidian cinema palette (`#090C12` with ambient `#131B2A` top gradient), glass-slate cards with subtle hairline borders, signature coral-gold (`#FF6B4A`) luminous focus rings, smooth `1.045x` spring focus scale + elevation shadow, capsule pill navigation tabs, `果视` brand header, and live top-right account status pill.

## [v1.0.4] - 2026-12-17

### Changed & Fixed (Real-Device Verified on Dangbei DBBOX-A2)
- **Short-Drama Style TV Remote Controls**:
  - **D-pad Down (`↓`)** now switches directly to the **Next Episode**; **D-pad Up (`↑`)** switches directly to the **Previous Episode** (verified on DBBOX-A2: `epIdx 0 -> 1 -> 0`).
  - **Menu key** or **Long-Press OK (`确认`)** opens the Episode Picker & Playback Settings panel; short-press **OK** pauses/resumes; **Left/Right (`←/→`)** seeks backward/forward.
  - Updated on-screen player HUD hints to match the new controls.
- **Complete Upstream Contact & Branding Cleanup**:
  - Removed leftover upstream WeChat QR asset (`wechat_qr.png`, ~91 KB) and `showWechatDialog()` completely.
  - Replaced Settings -> About & License dialog, update extra action, footer, `PlaybackConfigStore`, and `LibraryTransferServer` title with **GuoTelly (`果视`)** own identity (`qaqmin`, GitHub `qaqmin/guotelly`, Codeberg `min09577/guotelly`, and local LAN console URL) while retaining clean GPL-3.0-only open-source credits.

## [v1.0.3] - 2026-12-17

### Fixed & Improved (Real-Device Verified on Dangbei DBBOX-A2 / Allwinner H618)
- **Enhanced Search on TV LAN Console & Mobile**: Upgraded `/api/search` and Mobile search from `search()` to `searchEnhanced()`, returning significantly richer search results (verified on DBBOX-A2: `1 -> 5` hits for `甜宠`).
- **LAN Console `/api/play` & `/api/control` Parameter Compatibility**:
  - `/api/play` now accepts both 1-based `episode` and 0-based `episodeIndex` for direct episode jumping.
  - `/api/control` `seek` now supports both absolute `positionMs` and relative `deltaMs`.
  - `/api/control` `speed` now supports both `speed` and `value` keys.
- **Eliminated Repeated SELinux `sysfs_net` Audit Overhead**: Cached `GuoTellyLanConsole.lanIp()` for 60 seconds so polling `/api/status` and `/api/now_playing` no longer repeatedly enumerates network interfaces on Android 12 TV boxes.

## [v1.0.2] - 2026-12-16

### Added
- **GuoTelly Mobile Edition (`:mobile`, `com.guotelly.mobile`)**: Ultra-lightweight native Android phone client (**2.50 MB** release APK) sharing the pure-Kotlin `:core` engine with TV Edition in the same monorepo.
- **Hongguo Cloud Account Login & Bidirectional Sync**: Supports SMS verification code login, QR code scan login, and session import; automatically merges cloud favorites and watch history with local records (logging out never wipes local data) and uploads new favorites & episode progress back to the Hongguo cloud.
- **Storage Guard (Anti-Bloat)**: `0 B` video disk cache (pure in-memory CENC-MP4 streaming decryption), hard `24 MB` LRU cap for cover art disk cache with one-tap clear, and lightweight JSON library storage.
- **Mobile Vertical Theater**: Full-screen portrait ExoPlayer (`Media3 1.8.0`), swipe up/down for next/previous episode, episode picker, speed selector (`0.75x-2.0x`), quality cap (`480P/720P/1080P`), and `onResume` live shelf refresh.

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
