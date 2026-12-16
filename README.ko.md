<p align="center">
  <a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.ja.md">日本語</a> | <b>한국어</b>
</p>

# <p align="center">GuoTelly · 果视</p>
<p align="center"><strong>비공식 Hongguo 숏드라마 Android TV 클라이언트 | Pure Kotlin · Zero JNI · ~3 MB | Allwinner CedarC 녹색 화면 방지 | 상시 :8991 LAN 모바일 콘솔</strong></p>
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

## ✨ 주요 기능
- **초경량 ~3.0 MB APK (Zero JNI)**：Kotlin + Android Native View + Media3 기반. 32비트(`armeabi-v7a`) TV 박스와 64비트 Android TV(Android 7.0+) 모두 네이티브 지원.
- **Allwinner CedarC 디코더 보호**：Allwinner H616/H618 하드웨어 AVC 녹색 화면 이슈를 자동 감지해 `c2.android.avc.decoder` 소프트웨어 디코더를 우선 사용(`AUTO / SOFT / HARD` 전환 지원).
- **상시 `:8991` LAN 모바일 콘솔**：같은 Wi-Fi의 스마트폰에서 `http://<TV-IP>:8991` 접속 후 드라마 검색, 원하는 회차 바로 재생 푸시, 배속/취침 타이머/디코더 제어 지원.
- **메모리 스트리밍 CENC-MP4 복호화**：Media3 커스텀 `DataSource`로 저장 공간을 차지하지 않고 즉시 재생.

## 📄 라이선스
**GPL-3.0-only** ([LICENSE](LICENSE) 및 [NOTICE.md](NOTICE.md) 참고). 개인 학습 및 연구 목적의 비공식 클라이언트입니다.
