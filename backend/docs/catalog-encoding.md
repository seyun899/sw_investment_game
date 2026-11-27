# 종목 한글 인코딩 및 기존 데이터 복구

초기 종목 SQL은 UTF-8입니다. 클라이언트 문자셋을 지정하지 않고 입력하면 `코스모 에너지`가 `ì½”ìŠ¤ëª¨ ...`처럼 저장될 수 있습니다. DB와 HTTP가 UTF-8이어도 이미 잘못 입력된 문자열은 자동으로 복구되지 않습니다. 게임 생성 시 이름·카테고리를 복사하므로 기존 `games.progress_data.assets`도 함께 확인해야 합니다. 깨진 카테고리는 카테고리별 시장·증강·특수 효과의 일치 검사에도 영향을 줍니다.

`seed-assets.sql`은 INSERT 전에 `SET NAMES utf8mb4`를 실행하도록 수정했습니다. Compose의 새 DB 검증은 API에서 CSME의 이름이 `코스모 에너지`, 카테고리가 `에너지`인지 검사합니다.

## 기존 로컬 DB

저장소 루트에서 먼저 확인합니다. 기본 동작은 조회만 수행합니다.

```powershell
node scripts/repair-catalog-encoding.mjs
```

확인한 손상이 해당 유형이면 다음 명령으로 복구합니다.

```powershell
node scripts/repair-catalog-encoding.mjs --apply
```

스크립트는 Compose의 mysql 서비스와 컨테이너의 기존 루트 환경변수를 사용합니다. 실행 전에 `assets`, `games`를 `backend/target/encoding-backups/`에 mysqldump로 백업합니다. 백업과 임시 검사 파일은 Git에 포함하지 않습니다.

원본 데이터는 기존 seed SQL 한 곳에서 읽습니다. 원본 UTF-8을 Windows-1252로 잘못 해석한 값과 **정확히 일치하는** 이름·분류만 복구합니다. 이미 정상인 값과 사용자 정의 이름은 변경하지 않습니다. 한 트랜잭션에서 ID·symbol을 유지하고, 게임 JSON은 해당 이름·카테고리 경로만 JSON_SET으로 갱신합니다. 거래와 월 진행이 동시에 실행돼도 전체 JSON을 오래된 스냅샷으로 덮어쓰지 않습니다.

가격·잔액·보유 수량·거래·이력·이벤트 기록을 재계산하거나 초기화하지 않습니다. 따라서 깨진 분류 때문에 과거에 누락된 카테고리 효과도 소급 적용하지 않으며, 다음 결산부터 정상 분류로 판정합니다. 다른 유형의 손상은 자동 추정해서 변경하지 않습니다.

2026-11-27 로컬 복구 결과: 종목 48개, 기존 게임 1개를 복구했습니다. 8월, 현금 5,832,200원, 거래 1건 및 모든 가격·이벤트 이력이 그대로임을 API 응답 비교로 확인했습니다. 화면은 새로고침 후 다시 읽습니다.

복구 로직과 상태 보존 검증:

```powershell
node --test scripts/repair-catalog-encoding.test.mjs
```
