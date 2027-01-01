<p align="center">
  <a href="README.md">English</a> | <b>简体中文</b> | <a href="README.ja.md">日本語</a> | <a href="README.ko.md">한국어</a>
</p>

# <p align="center">GuoTelly · 果视</p>
<p align="center"><strong>红果短剧非官方 Android TV & 手机精简版客户端 | 纯 Kotlin · 零 JNI · 2.88 MB / 2.51 MB | 黑曜石影院 & 珊瑚金双端同步质感 | 红果云端双向同步 | 常驻 :8991 局域网遥控 | 电视端一键 OTA 更新</strong></p>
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

> ### 👤 维护者说明
> **`*Telly` 客厅与移动生态家族**成员，与 **BTelly（B视机）**、**LiveTelly（视界频道）**、**DouTelly（抖视）** 同源打造。
> 采用 **TV 版 + 手机精简版同仓库同步迭代**（类似 iPadOS ↔ iOS 的统一体验）：共享 `:core` 协议与同步核心，双端保持一致的黑曜石暗玻璃与珊瑚金旗舰视觉。
>
> - 📺 **电视版（`com.guotelly.tv`，约 2.88 MB）**：专为电视盒子与智能电视打造（Android 7.0+，兼容 32 位 `armeabi-v7a` 与 64 位），内置全志 CedarC 防绿屏护盾与设置内一键 OTA 更新。
> - 📱 **手机 & 安卓平板通用版（`com.guotelly.mobile`，约 2.6 MB）**：单安装包自适应直板手机、折叠屏与安卓平板（平板自动切换左侧导航栏 + 5–7 列片单 + 横屏双栏影院播放器 + 弹幕/热评 + 画中画 + 锁屏防误触 + 一键推客厅电视），`0 B` 视频落盘缓存 + `24 MB` 封面硬上限，可与电视版共存。
> - 🔄 **双平台同步镜像**：主仓库 [GitHub (`qaqmin/guotelly`)](https://github.com/qaqmin/guotelly) · 镜像仓库 [Codeberg (`min09577/guotelly`)](https://codeberg.org/min09577/guotelly)

---

## ☕ 随缘赞助（完全自愿）

本项目完全在业余时间用爱发电维护。如果果视刚好让你的客厅电视或手机刷剧更顺手，点一个 **Star** 就已经是最大的鼓励。

<p align="center">
    <img src="docs/images/sponsor_qr.png" alt="Sponsor QR (Binance · BEP-20)" width="320">
</p>
<p align="center"><i>币安钱包收款码 · USDT · BNB Smart Chain / BEP-20</i></p>

---

## ✨ 核心特性

| 特性 | 说明 |
|------|------|
| 🎨 **黑曜石影院 & 珊瑚金双端统一质感** | 对标 Apple tvOS / iOS 细节：微弱高光白毛玻璃细线边框、tvOS 双曲线弹簧焦点物理、iOS 按压回弹、双端呼吸微光骨架屏、`420ms` 海报实时取色氛围光 |
| ⚡ **极致轻量化（零 JNI）** | 纯 Kotlin + 原生 View + Media3，TV 版 `2.88 MB` / 手机版 `2.51 MB`，零广告零臃肿 SDK |
| ☁️ **红果云端账号双向同步** | 支持扫码 / 短信 / Cookie 导入登录，登录态实时刷新无需切页，完整分页拉取并双向同步 **收藏与播放历史**（退出登录后本地记录保留不丢失） |
| 🎬 **双端流畅刷剧交互** | 电视端：上下键直接切集、右上角磨砂切集胶囊、右侧滑入选集面板与柔和渐变 HUD；手机端：上下滑切集、双击弹性播放/暂停徽章、长按 `2.0x` 加速与暗玻璃 4 列选集面板 |
| 🛡️ **全志 CedarC 防绿屏护盾** | 自动识别全志硬解（`OMX.allwinner` / `c2.allwinner`），`AUTO` 模式优先 `c2.android.avc.decoder` 软解避开多片 H.264 绿屏，支持 `AUTO / SOFT / HARD` 随时切换 |
| 🧹 **手机端零缓存膨胀守护** | 内存流式 CENC-MP4 解密，`0 B` 视频磁盘写入，封面缓存硬限 `24 MB` LRU 并支持一键清空 |
| 📱 **常驻 `:8991` 局域网手机控制台** | 手机浏览器访问 `http://<电视IP>:8991` 即可搜剧、一键推送到电视起播，并遥控倍速（`0.5x–2.5x`）、定时休眠与解码器模式 |
| 📦 **独立 V1+V2 签名 & 一键 OTA** | 独立 RSA-4096 签名密钥，Release 附带 `update.json`（内置国内镜像回退链路）与 `SHA256SUMS.txt` 公开校验文件，电视端设置内可一键检测升级 |

---

## 🆕 更新记录

完整变更请查看 [CHANGELOG.md](CHANGELOG.md)。

### 🆕 v2.0.0（2027-01-02）— 安卓平板 / 折叠屏自适应通用版、横屏双栏影院播放器、弹幕热评、画中画与客厅电视投屏
- **平板与折叠屏自适应大屏 UI**：单 APK 通吃手机、折叠屏与安卓平板，解除强制竖屏并支持分屏多窗口；平板自动切换 **左侧导航栏（果视 Pad）** + **5–7 列自适应片单** + 书架双列布局。
- **平板横屏「双栏影院播放器」**：左半区 `9:16` 氛围光播放区，右半区常驻可折叠暗玻璃侧栏（**选集网格 | 弹幕/热评 | 简介**），不遮挡画面直接选集、点击热评时间戳秒跳转；新增 **防误触锁屏（`🔒`）**、**画中画小窗自动连播（PiP）**、外接键盘快捷键，以及 **一键推送到客厅 `GuoTelly TV (:8991)`**。
- **移动端/平板完整弹幕与热评**：接入 `:core` 原生签名弹幕引擎，新增轻量 Canvas 滚动弹幕层（字号 / 防遮字幕行数 / 透明度可调）与分集观众热评列表。
- **醒目开源品牌露出与防倒卖提示**：平板侧栏底部、首页顶栏与「我的」顶部卡片明文展示 `github.com/qaqmin/guotelly`，并新增仅首次安装弹出的防倒卖欢迎卡。

### 🆕 v1.9.0（2026-12-18）— 真机视觉精修：高光细线边框、当前集珊瑚金高亮与 6×6 对称设置页
- **TV 全局高光细线 & 当前集珊瑚金高亮**：为所有未聚焦按钮（如详情页「收藏」「完整简介」）与设置项补齐微弱高光白细线边框，当前播放集数格子升级为珊瑚金描边 + 粗体高亮与弹簧上浮。
- **6×6 对称设置页 + 局域网控制台直显**：设置页右侧新增第 6 项 **「局域网手机控制台 · http://<电视IP>:8991」**，实时展示局域网访问地址，同时让左右两列设置卡片完全对称。
- **手机端同步细节**：未选中胶囊同步高光白细线边框，并在「我的」页面补齐 GitHub 主页与 Codeberg 镜像直达入口。

### 🆕 v1.8.0（2026-12-18）— TV 海报续播进度条与错峰入场、手机暗玻璃详情卡与边缘亮度/音量手势
- **TV 海报底部珊瑚金续播进度条 & 错峰入场**：已观看短剧的海报底缘新增 `4dp` 珊瑚金进度条（与手机追剧书架视觉同源），首屏片单卡片加入 `22ms` 错峰渐入动效。
- **手机端暗玻璃剧集详情弹窗 & 更新弹窗**：长按手机海报卡片即可呼出黑曜石毛玻璃详情卡（含封面、简介、续播状态、一键云端收藏与珊瑚金起播按钮），同时将手机「检查新版本」弹窗全面暗玻璃化。
- **手机播放器边缘亮度与音量手势**：左侧边缘上下滑调亮度（`☀ XX%`）、右侧边缘上下滑调音量（`🔊 XX%`），中间区域保持上下滑切集与横向滑屏快进，互不干扰。
- **真机验收**：已在实体电视盒子（当贝 DBBOX-A2）覆盖安装并实测通过（`0` 崩溃），手机版同步通过云模拟器验收。

### 🆕 v1.7.0（2026-12-18）— 双端悬浮磨砂 OSD、手机滑屏快进、榜单奖牌与手机端更新检测
- **双端统一悬浮磨砂 OSD**：将播放时的倍速、弹幕开关、定时休眠、解码策略切换统一接入右上角黑曜石毛玻璃胶囊（珊瑚金圆点），彻底告别生硬的系统灰底 Toast。
- **手机端横向滑屏快进快退**：竖屏播放时左右滑动实时弹出毛玻璃居中进度预览胶囊（`⏩ 01:24 / 02:10  (+15s)`），松手精准定位。
- **手机热播榜奖牌 & 追剧进度条**：手机「热播榜」同步 TV 端金银铜 `TOP 1/2/3` 与 `#4+` 角标；「追剧书架」历史卡片新增 `3dp` 珊瑚金续播进度条，全卡片加入按压回弹物理，搜索加载升级呼吸骨架屏。
- **手机端内置更新检测 & 视图堆叠修复**：在「我的」新增「检查新版本」（内置国内镜像回退与直链下载），并修复切换画质/清缓存/退出登录时的视图重复叠加问题。

### 🆕 v1.6.0（2026-12-17）— TV 与手机精简版同步质感升级（iPadOS ↔ iOS 同频）
- **双端统一呼吸微光骨架屏**：TV 端首页/榜单/搜索与详情页 Hero 区、手机端首页 3 列片单均升级为黑曜石毛玻璃呼吸骨架屏，彻底告别纯文字加载提示。
- **双端统一动态海报氛围光**：将 TV 端 `420ms` 海报实时取色氛围背景同步至手机端首页首推封面。
- **手机播放器全面对齐 TV 黑曜石珊瑚金语言**：升级为影院级上下渐变遮罩、珊瑚金进度条与高亮态、右上角极简磨砂切集胶囊（`● 第 X 集 / 共 Y 集`，`1.8s` 自动淡出）、`200ms` 滑入淡出 HUD（`3.8s` 自动隐藏）、双击弹性播放/暂停图标、磨砂 `2.0x` 加速胶囊及暗玻璃 4 列网格选集面板。
- **细节对齐与修复**：TV 端切集胶囊升级珊瑚金呼吸圆点；手机端卡片边框统一为微弱高光白细线（`0x1FFFFFFF`），修复手机首页顶部模式胶囊切换。

### 🆕 v1.5.0（2026-12-17）— 详情页海报氛围光、磨砂切集胶囊与一键 OTA 打通
- **Apple TV+ 级动态海报氛围光**：详情页封面加载后毫秒级采样主色，收敛到影院低明度色调并通过 `420ms` 平滑渐变融入背景。
- **播放切集悬浮磨砂胶囊**：遥控器上下键切集时右上角滑入 `● 第 X 集 / 共 Y 集` 毛玻璃胶囊，`1.8s` 后自动淡出不遮挡画面。
- **TV 搜索页暗玻璃重塑**：A–Z 键盘区升级为黑曜石毛玻璃面板，主「搜索」按钮采用珊瑚金焦点态。
- **电视端一键 OTA 正式打通**：随发布上线 `update.json` 与国内镜像回退链路，电视端 **设置 → 版本与更新** 可直接一键升级。

### 🆕 v1.4.0（2026-12-17）— Apple tvOS / iOS 级流体动效物理
- 引入 tvOS 双曲线弹簧焦点物理（`235ms` `OvershootInterpolator(1.45f)` 上浮 + `16dp` 阴影 / `175ms` 柔和回落）、`220–240ms` 海报异步淡入、滑入淡出播放 HUD、控制中心式右侧滑入选集面板，以及手机端按压回弹物理与 `200ms` 标签页渐隐切换。

### 🆕 v1.3.0（2026-12-17）— 电视详情页 Hero 重塑 & 手机端主题统一
- 重构电视详情页 Hero 卡片（`18dp` 暗玻璃容器、`144×204dp` 圆角 `CENTER_CROP` 海报、珊瑚金 `▶` 主按钮、关联季视觉打磨），并将手机精简版全面统一至黑曜石影院 & 珊瑚金配色。

### 🆕 v1.2.0（2026-12-17）— 对标 B视机视觉重构与排行榜奖牌
- 重塑导航毛玻璃胶囊、`TOP 1/2/3` 金银铜排行榜奖牌，修复热度文字重复显示，清理「关于」页面为本仓库官方链接，升级 OTA 安装包匹配规则支持 `GuoTelly-TV-v*.apk`。

### 🆕 v1.1.0（2026-12-17）— 云端历史完整分页同步 & 扫码登录实时刷新
- 修复云端播放历史仅同步单页的问题（实现完整分页拉取与合并），扫码/短信登录后账号信息实时刷新无需切页，并优化电视端上下键直接切集逻辑。

### 🆕 v1.0.x（2026-12-16）— 架构奠基与手机精简版首发
- 搭建 `:core` / `:app` / `:mobile` 单仓库架构，落地全志 CedarC 防绿屏护盾、`:8991` 局域网手机控制台、Media3 内存流式 CENC-MP4 解密及手机精简版（`~2.5 MB`，`0 B` 视频磁盘缓存）。

---

## 📦 Release 附件说明

每次发布包含 4 个公开文件，**均不包含任何私钥、密码或个人隐私信息**：
- `GuoTelly-TV-v*.apk` — 电视版安装包（`com.guotelly.tv`）
- `GuoTelly-Mobile-v*.apk` — 手机精简版安装包（`com.guotelly.mobile`）
- `SHA256SUMS.txt` — 两个 APK 的公开 SHA-256 文件指纹，用于校验下载文件是否完整、未被篡改（并非签名密钥）
- `update.json` — 电视端 **设置 → 版本与更新** 读取的公开版本清单（仅含版本号、APK 文件名、大小、公开校验值与更新说明），用于一键自动检测与下载更新

---

## 📱 局域网手机控制台接口（`:8991`）

| 接口 | 方法 | 说明 |
|------|------|------|
| `/` | `GET` | 手机友好暗色网页控制台（搜剧、一键推送电视起播、倍速/休眠/解码器切换） |
| `/api/status` · `/api/now_playing` | `GET` | 实时 JSON 状态（版本、设备、CedarC 状态、解码模式、当前剧集/集数/进度、倍速、休眠定时） |
| `/api/search?q=<关键词>` | `GET` | 实时搜剧并返回 JSON 结果 |
| `/api/play` | `POST` | `{"bookId":"...", "title":"...", "episode":1}` — 直接在电视端打开并起播 |
| `/api/control` | `POST` | `{"action":"toggle_pause\|next\|prev\|seek\|speed\|sleep_timer\|decoder_mode", ...}` |

---

## 🔨 从源码构建

```bash
git clone https://github.com/qaqmin/guotelly.git
cd guotelly
./gradlew :core:test :app:assembleRelease :mobile:assembleRelease
```

## 📺 `*Telly` 客厅大屏全家桶

| 项目 | 平台 | 简介 |
| :--- | :--- | :--- |
| **[BTelly（B视机）](https://github.com/qaqmin/btelly)** | Android TV / 车机 | 第三方 Bilibili 大屏客户端 · 双内核 · 弹幕评论 · 空降助手 |
| **[LiveTelly（视界频道）](https://github.com/qaqmin/livetelly)** | Android TV | 轻量级电视直播 + 视界影院点播 + 手机 `:8989` 遥控 |
| **[DouTelly（抖视）](https://github.com/qaqmin/doutelly)** | Android TV | 原生大屏抖音客户端 · Media3 硬解 · 60fps 滚动弹幕 · 蓝光直播 |
| **GuoTelly（果视）** *（当前仓库）* | Android TV & 手机 | 纯 Kotlin 零 JNI 红果短剧双端客户端 · 云同步 · `:8991` 遥控 |

## 📄 开源协议与致谢

本项目采用 **GPL-3.0-only** 协议开源，完整第三方致谢见 [LICENSE](LICENSE) 与 [NOTICE.md](NOTICE.md)（`fyworld/hongguoTV`、`N3urda/hongguoTV`、`drpys`）。

> **⚠️ 免责声明：** 本项目为非官方第三方客户端，仅限个人学习与技术研究使用，与红果短剧及其运营方无任何关联。
