<p align="center">
  <a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <b>日本語</b> | <a href="README.ko.md">한국어</a>
</p>

# <p align="center">GuoTelly · 果视</p>
<p align="center"><strong>非公式 Hongguo ショートドラマ Android TV & Mobile Lite クライアント | Pure Kotlin · Zero JNI · ~2.88 MB / ~2.51 MB | Obsidian Cinema & Coral-Gold | 双方向クラウド同期 | 一鍵 OTA</strong></p>

---

## ✨ 主な機能

- **TV 版 (`com.guotelly.tv`, ~2.88 MB) & Mobile Lite 版 (`com.guotelly.mobile`, ~2.51 MB)** を同一モノレポ（共通 `:core`）で同期開発。
- **Obsidian Cinema & Coral-Gold デザイン**：tvOS デュアルカーブ・スプリングフォーカス、iOS タップ物理、ブリージング・シマー骨格ローディング、`420ms` ポスター動的アンビエントグロー。
- **クラウドアカウント双方向同期**：QR / SMS / Cookie ログインに即時反映し、お気に入り・視聴履歴を全ページ同期。
- **Allwinner CedarC 緑画面対策 & `:8991` LAN コンソール**：TV 向けデコーダー自動保護、スマホブラウザからの検索・ワンタップ TV 再生に対応。
- **Mobile ストレージ保護**：動画ディスクキャッシュ `0 B`（メモリ内ストリーミング CENC-MP4 復号）、カバーキャッシュ上限 `24 MB` LRU。

## 🆕 更新履歴（ハイライト）

詳細は [CHANGELOG.md](CHANGELOG.md) をご覧ください。

- **v1.9.0 (2026-12-18)**：実機画面レビューに基づく TV ボタン/設定行のスペキュラ細線、再生中話数のコーラルゴールド強調、6×6 対称設定＆`:8991` LAN コンソール表示、Mobile 側細線＆リポジトリリンク追加。
- **v1.8.0 (2026-12-18)**：TV ポスター進捗バー＆カスケード表示、Mobile 長押しダークガラス詳細シート＆更新ダイアログ、Mobile プレーヤー左右エッジ輝度/音量ジェスチャー追加（実機検証済み）。
- **v1.7.0 (2026-12-18)**：TV・Mobile 統合フロスト OSD カプセル、Mobile 横スワイプシーク＆プレビュー、Mobile ランキング `TOP 1/2/3` メダル・視聴進捗バー・アプリ内更新チェック対応。
- **v1.6.0 (2026-12-17)**：TV & Mobile 同期シマー骨格ローディング、Mobile ホーム動的ポスターアンビエントグロー、Mobile プレーヤーを Obsidian-Coral（グラデーション HUD・右上切替カプセル・ダークガラス話数グリッド）へ刷新。
- **v1.5.0 (2026-12-17)**：TV 詳細ページ動的ポスターアンビエントグロー、右上フロスト切替カプセル、TV 検索ガラスパネル、`update.json` によるアプリ内ワンクリック OTA 対応。
- **v1.4.0 (2026-12-17)**：Apple tvOS / iOS 流体モーション物理、ポスタークロスフェード、スライド HUD / 話数パネル。
- **v1.3.0 / v1.2.0 / v1.1.0**：TV 詳細 Hero カード刷新、ランキングメダル、全ページ視聴履歴同期＆ログイン即時反映、上下キー直接話数切替。

## 📦 リリースファイルについて

- `GuoTelly-TV-v*.apk` / `GuoTelly-Mobile-v*.apk`：TV 版 / モバイル版 APK
- `SHA256SUMS.txt`：ダウンロード整合性検証用の公開 SHA-256 チェックサム（秘密鍵は含まれません）
- `update.json`：TV 設定の自動アップデート用公開メタデータ（バージョン・APK 名・サイズ・公開 SHA-256 のみ）

## 📄 ライセンス

**GPL-3.0-only** — [LICENSE](LICENSE) / [NOTICE.md](NOTICE.md) を参照してください。
