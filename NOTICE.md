# Third-Party Notices & Attribution

GuoTelly (`com.guotelly.tv`) is licensed under the GNU General Public License v3.0 only (`GPL-3.0-only`).

This project incorporates and adapts protocol, media decryption, and TV core modules from:
- `fyworld/hongguoTV` (GPL-3.0-only) — `:core` Kotlin Hongguo protocol, CENC-MP4 streaming decryption, and native TV UI skeleton.
- `N3urda/hongguoTV` (GPL-3.0-only) — upstream Android TV framework and codec capability probing.
- `drpys` (GPL-3.0-only) — upstream request signing and crypto references.

GuoTelly adds `*Telly`-family hardware adaptations (Allwinner CedarC auto-software AVC decoder guard for Dangbei DBBOX-A2 / Xiaomi TV compatibility), always-on `:8991` LAN Web Console & REST API, and dedicated signing/OTA packaging.
