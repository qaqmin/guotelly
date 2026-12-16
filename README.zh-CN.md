<p align="center">
  <a href="README.md">English</a> | <b>简体中文</b> | <a href="README.ja.md">日本語</a> | <a href="README.ko.md">한국어</a>
</p>

# <p align="center">果视 · GuoTelly</p>
<p align="center"><strong>红果短剧 Android TV 非官方原生客户端 | 纯 Kotlin · 零 JNI · ~3 MB | 全志 CedarC 自动防绿屏 | 常驻 :8991 手机局域网控制台 | Media3 内存流式解密</strong></p>
<p align="center">
    <a href="https://github.com/qaqmin/guotelly/releases/latest">
        <img alt="Latest Release" src="https://img.shields.io/github/v/release/qaqmin/guotelly?style=flat&color=blue">
    </a>
    <a href="https://github.com/qaqmin/guotelly/blob/main/LICENSE">
        <img alt="License" src="https://img.shields.io/badge/License-GPL%203.0-green.svg">
    </a>
    <img alt="API" src="https://img.shields.io/badge/API-24%2B-brightgreen">
    <img alt="Zero JNI" src="https://img.shields.io/badge/ABI-全架构零JNI-blue">
    <a href="https://codeberg.org/min09577/guotelly">
        <img alt="Codeberg 镜像" src="https://img.shields.io/badge/镜像-Codeberg-2185D0">
    </a>
</p>

---

> ### 👤 维护者小记
> 属于 **`*Telly` 客厅大屏家族**（与 **BTelly B视机**、**LiveTelly 视界频道**、**DouTelly 抖视** 一脉相承）。
> 专为国产电视盒子与智能电视打造，主打轻量化、自主可控的抗风控维护，以及针对真实盒子硬件的解码排坑。
>
> - 📺 **核心适配设备**：当贝 DBBOX-A2（全志 H618，32 位 `armeabi-v7a`，Android 12）与小米电视 / 各类 Android TV 盒子（Android 7.0+）
> - 🔄 **双仓库同步**：主仓 [GitHub (`qaqmin/guotelly`)](https://github.com/qaqmin/guotelly) · 备用镜像 [Codeberg (`min09577/guotelly`)](https://codeberg.org/min09577/guotelly)

---

## ☕ 随缘赞助

本项目利用业余时间用爱发电维护。如果果视刚好让你的客厅电视刷短剧更顺手，点个 **Star** 就是最大的鼓励。

<p align="center">
    <img src="docs/images/sponsor_qr.png" alt="Sponsor QR (Binance · BEP-20)" width="320">
</p>
<p align="center"><i>Binance 钱包二维码 · USDT · BNB Smart Chain / BEP-20</i></p>

---

## ✨ 核心亮点

| 特性 | 说明 |
|------|------|
| ⚡ **极致轻量化（~3.0 MB）** | 纯 Kotlin + Android 原生 View + Media3，**零 JNI 库**，通吃 32 位 `armeabi-v7a` 盒子与 64 位智能电视 |
| 🛡️ **全志 CedarC 自动防绿屏** | 继承 LiveTelly / BTelly 实机经验，自动识别全志硬解并优先启用 `c2.android.avc.decoder` 软解 H.264，支持 **自动防绿屏 / 强制软解 / 优先硬解** 随时切换 |
| 📱 **常驻 `:8991` 手机控制台** | 同局域网手机浏览器打开 `http://<电视IP>:8991`，支持搜剧一键直推起播指定集数、播放/暂停、上下集、倍速、定时停止与解码切换 |
| 🔐 **内存流式 CENC-MP4 解密** | Media3 自定义 `DataSource` 通过 HTTP Range 按需分片并在内存中实时解密，不写满电视闪存 |
| 🔀 **双轨采集与热更新配置** | 官网 SSR 优先 + App 接口回退，支持播放形态记忆与远端配置热更新 |
| 🎬 **纯正大屏追剧体验** | 分段选集面板、自动连播与跨季连播、官方时间轴弹幕、本机续播记录与可选云账号同步 |
| 📦 **独立签名与国内加速 OTA** | 独立 RSA-4096 V1+V2 双签密钥保障长期覆盖升级，内置 SHA-256 与签名校验及国内镜像加速更新 |

---

## 📱 局域网控制台接口（`:8991`）

| 路径 | 方法 | 说明 |
|------|------|------|
| `/` | `GET` | 手机端暗色 Web 控制台（搜剧、直推起播、倍速/定时/切集/切解码） |
| `/api/status` · `/api/now_playing` | `GET` | 查询当前设备、解码策略、剧集、集数、播放进度、倍速与定时状态 |
| `/api/search?q=关键词` | `GET` | 实时搜索红果短剧并返回 JSON 列表 |
| `/api/play` | `POST` | `{"bookId":"...", "title":"...", "episode":1}` — 推送到电视并自动起播指定集数 |
| `/api/control` | `POST` | `{"action":"toggle_pause\|next\|prev\|seek\|speed\|sleep_timer\|decoder_mode", ...}` |

---

## 🔨 源码构建

```bash
git clone https://github.com/qaqmin/guotelly.git
cd guotelly
./gradlew :core:test :app:assembleRelease
```

## 📄 开源协议与声明

本项目遵循 **GPL-3.0-only** 协议开源，完整上游来源归属见 [LICENSE](LICENSE) 与 [NOTICE.md](NOTICE.md)（感谢 `fyworld/hongguoTV`、`N3urda/hongguoTV`、`drpys` 等开源项目）。

> **⚠️ 免责声明**：本项目仅为个人学习研究与技术交流用途的非官方客户端，与红果短剧官方无任何关联，严禁用于任何商业用途。

## 手机轻量版（`:mobile` · `com.guotelly.mobile`）

同仓库新增 **果视手机轻量版**（与电视版共用 `:core` 协议与解密内核，双端可同时独立安装）：

- **极致轻巧（约 2.50 MB）**：对比官方客户端动辄 1-2 GB 空间占用，纯原生 View + Media3，零多余 SDK。
- **红果账号云端同步**：支持 **短信验证码 / 扫码 / 会话导入** 登录红果账号，双向同步 **收藏与观看记录**，退出登录仍保留本机记录，换机不丢进度。
- **空间守护**：视频流 **0 B 落盘缓存**（纯内存 CENC-MP4 流式解密），封面图磁盘缓存硬限 **24 MB** 自动 LRU 淘汰并支持一键清空。
- **竖屏沉浸播放**：上下滑动切集、选集面板、0.75x-2.0x 倍速、480P/720P/1080P 清晰度上限，随时随地刷剧。
