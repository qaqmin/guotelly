<p align="center">
  <a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.ja.md">日本語</a> | <b>한국어</b>
</p>

# <p align="center">GuoTelly · 果视</p>
<p align="center"><strong>비공식 Hongguo 숏드라마 Android TV & Mobile Lite 클라이언트 | Pure Kotlin · Zero JNI · ~2.88 MB / ~2.51 MB | Obsidian Cinema & Coral-Gold | 양방향 클라우드 동기화 | 원클릭 OTA</strong></p>

---

## ✨ 주요 기능

- **TV 에디션 (`com.guotelly.tv`, ~2.88 MB) & Mobile Lite (`com.guotelly.mobile`, ~2.51 MB)** 단일 모노레포(`:core` 공유) 동시 업그레이드.
- **Obsidian Cinema & Coral-Gold 디자인**: tvOS 듀얼 커브 스프링 포커스, iOS 터치 스프링, 쉬머 스켈레톤 로딩, `420ms` 포스터 동적 앰비언트 글로우.
- **클라우드 계정 양방향 동기화**: QR / SMS / 쿠키 로그인 즉시 반영, 즐겨찾기 및 전체 페이지 시청 기록 동기화.
- **Allwinner CedarC 녹색 화면 방지 & `:8991` LAN 콘솔**: TV 디코더 자동 보호 및 모바일 브라우저 원격 검색/재생 푸시 지원.
- **모바일 저장공간 보호**: 동영상 디스크 캐시 `0 B`(인메모리 CENC-MP4 스트리밍 복호화), 커버 캐시 `24 MB` LRU 상한.

## 🆕 최근 업데이트

전체 변경 이력은 [CHANGELOG.md](CHANGELOG.md)를 참고하세요.

- **v1.9.0 (2026-12-18)**: 실기기 화면 점검 기반 TV 버튼·설정 항목 스페큘러 헤어라인, 현재 회차 코랄 골드 강조, 6×6 대칭 설정 및 `:8991` LAN 콘솔 표시, 모바일 헤어라인 및 저장소 링크 추가.
- **v1.8.0 (2026-12-18)**: TV 포스터 시청 진행률 바 및 순차 등장 모션, 모바일 길게 누르기 다크 글래스 상세 시트·업데이트 다이얼로그, 플레이어 좌우 엣지 밝기/볼륨 제스처 추가(실기기 검증 완료).
- **v1.7.0 (2026-12-18)**: TV·모바일 통합 플로팅 글래스 OSD, 모바일 가로 스와이프 탐색 프리뷰, 모바일 랭킹 `TOP 1/2/3` 메달·시청 진행률 바·인앱 업데이트 확인 지원.
- **v1.6.0 (2026-12-17)**: TV·모바일 통합 쉬머 스켈레톤, 모바일 홈 포스터 앰비언트 글로우, 모바일 플레이어 Obsidian-Coral 전면 개편(그라데이션 HUD·우측 상단 회차 캡슐·다크 글래스 회차 그리드).
- **v1.5.0 (2026-12-17)**: TV 상세 페이지 동적 포스터 앰비언트 글로우, 플로팅 회차 전환 캡슐, 글래스 TV 검색, `update.json` 인앱 원클릭 OTA 지원.
- **v1.4.0 (2026-12-17)**: Apple tvOS / iOS 유체 모션 물리, 포스터 크로스페이드, 슬라이드 HUD 및 회차 패널.
- **v1.3.0 / v1.2.0 / v1.1.0**: TV 상세 Hero 카드 개편, 랭킹 메달, 전체 페이지 시청 기록 동기화 및 로그인 즉시 갱신, 상하 키 직접 회차 전환.

## 📦 릴리스 파일 안내

- `GuoTelly-TV-v*.apk` / `GuoTelly-Mobile-v*.apk`: TV / 모바일 설치 파일
- `SHA256SUMS.txt`: 다운로드 무결성 확인용 공개 SHA-256 체크섬 (개인 키나 비밀번호 미포함)
- `update.json`: TV 설정 내 원클릭 OTA 업데이트용 공개 매니페스트 (버전·파일명·크기·공개 SHA-256만 포함)

## 📄 라이선스

**GPL-3.0-only** — 자세한 내용은 [LICENSE](LICENSE) 및 [NOTICE.md](NOTICE.md)를 참고하세요.
