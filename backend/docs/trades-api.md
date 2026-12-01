# 매수·매도 API

`pendingAugments`가 있으면 `409 AUGMENT_REQUIRED`로 거래를 거부합니다. [증강 선택 API](special-event-chain-api.md)를 먼저 완료하세요. 거래 후에도 뉴스·특수 이벤트·증강 상태는 유지합니다.

게임 생성·조회 및 DB 실행 조건은 [game-api.md](game-api.md)를 따릅니다.
거래는 `db` 프로필에서 활성화됩니다.

## POST /api/games/{gameId}/trades

```json
{"assetId":"1","side":"buy","quantity":2}
```

- `assetId`: 게임 생성·조회 응답의 종목 ID 문자열입니다. 종목 대응은 `symbol`로 하고 거래 요청에는 API가 준 ID를 사용합니다.
- `side`: 기존 프론트의 값과 동일한 `buy` 또는 `sell`입니다.
- `quantity`: 1부터 2,147,483,647까지 JSON 정수입니다. 0, 음수, 소수, `1.0`, 문자열 `"1"`, boolean, null, 범위 밖 값은 거부합니다.
- UUID, 종목, 거래 방향, 수량을 검증합니다. 요청의 가격·현금·평균가·거래 금액은 상태 결정에 사용하지 않습니다.

성공 시 HTTP 200으로 **갱신된 전체 게임 상태**를 반환합니다. 생성·조회 응답과 같은 구조이며,
`cash`, `positions`, `trades`가 바뀝니다. 예를 들어 초기 가격 10,000원인 종목을 2주 사면
현금은 9,980,000원, 해당 종목 수량은 2, 평균 매입가는 10,000원이 됩니다.
같은 응답의 `portfolio`에는 체결 후 보유분으로 계산한 평가액과 수익률이 들어갑니다. [포트폴리오 응답](game-api.md#포트폴리오-평가)
`trades`의 최신 항목에는 서버가 만든 UUID, 현재 월, 종목 ID, 방향, 수량, 체결 가격과 총액이 들어갑니다.

```bash
curl -i -X POST http://localhost:8080/api/games/GAME_UUID/trades \
  -H 'Content-Type: application/json' \
  -d '{"assetId":"1","side":"buy","quantity":2}'
```

## 기존 기준과 계산

기존 프론트 `68c691c`의 `gameState.ts`와 `gameTransactions.ts`를 기준으로 삼았습니다.

- 체결 가격은 서버의 해당 게임 현재 가격입니다. 카탈로그 가격이 나중에 바뀌어도 기존 게임의 가격을 대신 쓰지 않습니다.
- 수수료는 없고 거래가 월을 진행시키지는 않습니다. `PLAYING` 상태에서 거래하고 `FINISHED`에서는 거부합니다.
- 매수 총액만큼 현금을 차감하고 수량을 늘립니다. 잔액이 부족하면 거래하지 않습니다.
- 평균 매입가는 `(기존 평균가 × 기존 수량 + 매수 총액) / 새 수량`으로 계산합니다.
- 일부 매도는 평균가를 유지하고 수량을 줄입니다. 전량 매도는 보유분을 제거합니다. 보유 수량보다 많이 팔 수 없습니다.
- 현금·체결 가격·총액은 원 단위 long 정수입니다. 총액·현금·보유 수량의 산술 오버플로를 거부합니다.
- 원 단위로 평균가를 미리 반올림하지 않습니다. 프론트에 명시가 없는 나눗셈 정밀도는
  Java BigDecimal DECIMAL128(유효숫자 34자리, HALF_EVEN)으로 정했습니다.
- MySQL JSON 숫자 저장의 부동소수점 반올림을 피하기 위해 **저장 JSON의 평균가만 십진 문자열**로 보존합니다.
  API의 `positions[assetId].averagePrice`는 기존 프론트가 사용하는 JSON 숫자입니다.

## 트랜잭션과 동시 요청

한 거래의 게임 읽기·검증·현금/보유분/거래 내역 변경을 하나의 DB 트랜잭션으로 처리합니다.
`vw_games`를 통해 해당 게임 행을 `SELECT ... FOR UPDATE`로 잠근 뒤 최신 상태로 계산합니다.
따라서 동시에 현금 이상을 매수하거나 같은 보유분을 두 번 매도할 수 없습니다.
뷰 SELECT와 `progress_data` 컬럼 UPDATE 권한으로 동작하며 별도 테이블·권한을 추가하지 않습니다.
[월 진행·12월 종료](monthly-api.md)도 같은 게임 행 잠금 규칙을 사용합니다.

검증 실패 시 현금·보유분·거래 내역은 전부 그대로입니다. 실패한 거래는 내역에 추가하지 않습니다.
동일한 유효 요청의 재전송은 별도 거래입니다. 현재 API에는 중복 요청 식별 키가 없으므로
프론트에서는 응답 대기 중 중복 제출이나 거래 POST의 자동 재시도를 하지 않아야 합니다.

## 오류

오류 본문은 `{"code":"...","message":"..."}` 형식입니다.

| HTTP | code | 의미 |
|---|---|---|
| 400 | INVALID_TRADE | 요청 JSON, 필수 값, 방향 또는 수량 오류 |
| 400 | INVALID_TRADE_AMOUNT | 금액 또는 보유 수량의 허용 범위 초과 |
| 400 | INVALID_GAME_ID | 게임 UUID 형식 오류 |
| 404 | GAME_NOT_FOUND | 없는 게임 |
| 404 | ASSET_NOT_FOUND | 해당 게임에 없는 종목 |
| 409 | INSUFFICIENT_CASH | 잔액 부족 |
| 409 | INSUFFICIENT_HOLDINGS | 보유 수량 부족 |
| 409 | GAME_FINISHED | 종료된 게임 |
| 500 | INVALID_GAME_STATE | 저장된 현금·가격·보유분 오류 |
| 500 | GAME_STATE_INVALID | 지원하지 않는 저장 버전 |
| 503 | DATABASE_UNAVAILABLE | DB 접근 또는 트랜잭션 시작 실패 |

## 검증

```bash
./mvnw --batch-mode --no-transfer-progress -DfailIfNoTests=true -Pmysql-integration verify
```

도메인 테스트로 가중평균·일부/전량 매도·산술 범위를 검증합니다.
임시 MySQL 8.4와 뷰 권한만 가진 계정으로 실제 저장·조회, 실패 시 미변경,
평균가 정밀도 보존, 게임 간 독립성, 동시 매수·매도의 잔액/수량 보호를 검증합니다.
기존 프론트 및 DB 팀 파일은 이 기능에서 변경하지 않았습니다.
