# Cobble Casino (코블 카지노) — 작업 안내

마인크래프트 Java **26.3** + **NeoForge 26.3.0.99** 모드. 패키지 `com.snolred.cobblecasino`, 모드 ID `cobblecasino`.
사용자(스놀레드)와는 **항상 한국어**. 긴 코드는 파일로. 야생 플러스와 **연동하지 않는** 독자 모드.

- 빌드: 로컬에 마크 환경이 없음 → GitHub Actions (`.github/workflows/build.yml`). 결과 로그는 `ci-log` 브랜치, jar 는 릴리스 `latest`.
- 26.x API 는 이름이 많이 바뀜. 모르면 야생 플러스 저장소(t01021732295-spec/wild-plus) 코드를 참고.
- 리소스는 `tools/gen_assets.py` 가 생성 (직접 JSON 고치지 말고 생성기를 고칠 것).
- 돈 계산은 모두 서버(`bank/`), 화면은 `CasinoNet.State` 로 받은 상태만 그린다 (`client/`).
- 게임 계산(`game/`): 판돈은 `Wager.take`(더러운 칩 먼저), 지급은 `Wager.pay`(원금은 낸 칩 그대로, 이익은 더러운 칩), 기록은 `Wager.settle`.
- 설정: `CasinoConfig` (SERVER 설정) — 클라이언트 화면에서 읽지 말 것 (멀티에서 터짐).

커밋 메시지 끝에:
```
Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
```
