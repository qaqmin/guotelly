# 果视 GuoTelly (`com.guotelly.tv`)

`*Telly` 家族（BTelly / LiveTelly / DouTelly）的红果短剧 Android TV 原生客户端。

## 核心特性
- **纯 Kotlin 零 JNI 原生包**：全面兼容 32 位 (`armeabi-v7a`) 与 64 位 (`arm64-v8a`) 电视盒子及小米电视（最低 Android 7.0 / API 24）。
- **当贝 / 全志 CedarC & 小米电视解码保护**：内置 `GuoTellyDecoderGuard`，自动探测全志 H616/H618 CedarC 硬解并优先使用 `c2.android.avc.decoder` 软解防多片 H.264 绿屏，支持播放菜单一键切换 `自动防绿屏 / 强制软解 / 优先硬解`。
- **手机局域网控制台 (`:8991`)**：同一 Wi-Fi 下手机浏览器打开 `http://<电视IP>:8991` 即可搜剧推送到电视、远程控制播放/切集/切换解码器，并开放 `/api/status`、`/api/search`、`/api/play`、`/api/control` 接口。
- **双轨源与热更新配置**：官网 SSR 优先 + App 接口回退，支持 Spade-A CENC-MP4 内存流式解密与远端配置热更新。

## 许可证
本项目按 `GPL-3.0-only` 开源，完整归属说明见 [NOTICE.md](NOTICE.md)。
