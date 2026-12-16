<p align="center">
  <a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <b>日本語</b> | <a href="README.ko.md">한국어</a>
</p>

# <p align="center">GuoTelly · 果视</p>
<p align="center"><strong>非公式 Hongguo ショートドラマ Android TV クライアント | Pure Kotlin · Zero JNI · ~3 MB | Allwinner CedarC グリーンスクリーン対策 | 常駐 :8991 LAN スマホ操作コンソール</strong></p>
<p align="center">
    <a href="https://github.com/qaqmin/guotelly/releases/latest">
        <img alt="Latest Release" src="https://img.shields.io/github/v/release/qaqmin/guotelly?style=flat&color=blue">
    </a>
    <a href="https://github.com/qaqmin/guotelly/blob/main/LICENSE">
        <img alt="License" src="https://img.shields.io/badge/License-GPL%203.0-green.svg">
    </a>
    <img alt="API" src="https://img.shields.io/badge/API-24%2B-brightgreen">
    <a href="https://codeberg.org/min09577/guotelly">
        <img alt="Codeberg Mirror" src="https://img.shields.io/badge/Mirror-Codeberg-2185D0">
    </a>
</p>

---

## ✨ 主な機能
- **超軽量 ~3.0 MB APK（Zero JNI）**：Kotlin + Android Native View + Media3 で構築。32-bit (`armeabi-v7a`) TV ボックスおよび 64-bit Android TV（Android 7.0+）にネイティブ対応。
- **Allwinner CedarC デコーダー保護**：Allwinner H616/H618 のハードウェア AVC グリーンスクリーンを自動検出し、`c2.android.avc.decoder` を優先適用（`AUTO / SOFT / HARD` 切替対応）。
- **常駐 `:8991` LAN コンソール**：同一 Wi-Fi のスマホから `http://<TV-IP>:8991` を開き、作品検索・指定話数の即時再生プッシュ・再生速度・スリープタイマー・デコーダー切替が可能。
- **メモリ内ストリーミング CENC-MP4 復号**：Media3 カスタム `DataSource` によりストレージを消費せず高速再生。

## 📄 ライセンス
**GPL-3.0-only**（詳細は [LICENSE](LICENSE) および [NOTICE.md](NOTICE.md) を参照）。個人学習・研究目的の非公式クライアントです。
