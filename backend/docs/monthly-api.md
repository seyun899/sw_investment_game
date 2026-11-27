# 월 진행 API

게임 생성·DB 연결은 [game-api.md](game-api.md), 거래는 [trades-api.md](trades-api.md)를 따릅니다.
월 진행에는 별도 Java 서비스인 Market Engine이 필요합니다.

## POST /api/games/{gameId}/months/next

```json
{"currentMonth":1}
```

`currentMonth`는 프론트가 마지막으로 조회한 현재 월이며 1~12 사이의 JSON 정수입니다.
문자열, 소수, null은 거부합니다. 가격·시드·다음 월은 서버가 결정합니다.
성공하면 HTTP 200으로 전체 GameResponse를 반환합니다. 기본 1개월, 특수 이벤트가 있으면 최대 2개월 진행하며 가격·변동률·이력을 함께 갱신합니다.
보유 수량·평균가·거래 내역은 유지하고 현금에는 증강·돌발·특수 효과를 반영합니다. 변동률은 `(새 가격 - 이전 가격) / 이전 가격 × 100`입니다.
다음 플레이 가능한 달에 일반 이벤트(증강) 3개를 제공하고 하나를 선택하면 거래를 시작합니다. 선택한 이벤트만 그 턴 결산에 1회 적용하며, 별도 시장 이벤트 자동 추첨은 하지 않습니다. 상세 계약은 [뉴스·특수 이벤트 및 일반 이벤트 선택](special-event-chain-api.md)을 따릅니다.
프론트 차트는 기존 `histories[assetId]`의 `{month,price}` 배열을 사용합니다.

**1월 시작 후 총 11개월의 결산(강제 경과 포함)으로 12월에 도달하면 FINISHED로 변경하고 games.ended_at을 UTC 시각으로 기록합니다.**
월 진행 응답의 `portfolio`는 새 가격을 반영합니다. 12월에는 여기서 최종 총자산과 수익률을 확인할 수 있습니다. 이후 거래·월 진행은 거부합니다. 종료 화면에서 닉네임을 받아 결과를 등록할 수 있습니다. [포트폴리오 응답](game-api.md#포트폴리오-평가) · [결과 제출](result-api.md)

## 중복 진행과 장애

- 거래와 같은 게임 행을 SELECT ... FOR UPDATE로 잠근 뒤 저장된 월과 요청 월을 비교합니다.
- 같은 월로 동시에 요청하면 1건만 성공하고 나머지는 409 MONTH_MISMATCH가 됩니다.
- 응답 유실 후 같은 currentMonth로 재요청해도 추가 월을 진행하지 않습니다. 이미 반영됐다면 409를 받고 GET으로 확인합니다.
- 계산 요청·검증·게임 상태/종료 시각 저장은 하나의 백엔드 트랜잭션입니다.
- 엔진 연결 제한은 2초, 응답 제한은 3초이며 자동 재시도하지 않습니다.
- 통신 오류·시간 초과·버전/월 오류·종목 누락/추가·소수/0/음수/long 범위 밖 가격이면 저장하지 않습니다.
- HTTP/JSON 형식은 유효하지만 계약을 어긴 응답은 502, 통신·HTTP 오류나 JSON 해석 실패는 503입니다.

## 기존 데이터와 알고리즘 v1

- DB의 min_change_rate/max_change_rate를 퍼센트 단위로 사용합니다. 10은 10%, -2.5는 -2.5%입니다.
- 범위는 게임 생성 시 JSON에 복사합니다. 이후 카탈로그 변경을 기존 게임에 소급 적용하지 않습니다.
- 생성 시 -100% 이상, 999.99% 이하, 소수 둘째 자리까지, 최소값 ≤ 최대값인지 검증합니다.
- 이전 JSON에 범위 필드가 없으면 0/0으로 읽습니다. API 응답에는 이 내부 필드를 추가하지 않습니다.
- 변동률도 평균가와 같이 저장 JSON에는 십진 문자열로 보존하고 API에는 숫자로 반환해 JSON 저장 중 정밀도 손실을 막습니다.
- DB 기본값과 수동 종목 SQL은 0/0이므로 별도 범위를 설정하지 않은 게임의 가격은 그대로입니다.
- 프론트 mockMarket의 순번 기반 변동·이벤트 선택은 시연용이므로 서버 규칙으로 사용하지 않습니다.
- 엔진은 seed(long), month(int), previousPrice(long), 최소/최대 변동률 basis point(int),
  ID UTF-8 길이(int)와 바이트를 big-endian 순서로 SHA-256에 넣습니다. 해시 앞 8바이트를
  Java 21 SplittableRandom 시드로 사용해 최소~최대 범위에서 0.01% 단위 값을 균등 추출합니다.
- 가격은 원 단위 HALF_UP 반올림, 최소 1원이며 long 초과는 실패입니다. 종목 순서·프로세스 재시작에 영향받지 않습니다.
- 버전 1 고정 테스트 벡터: seed=Long.MIN_VALUE, month=2, 범위=-5~8%, 종목 1/직전 10000 → 10587, 종목 2/직전 20000 → 20948.
- 알고리즘 변경 시 버전과 게임 저장 형식의 호환 정책을 함께 변경해야 합니다.
- 시드는 게임별로 독립 생성하지만 0/0 같은 고정 범위에서는 시드가 달라도 가격이 같을 수 있습니다.

## 실행

터미널 1에서 `cd market-engine` 후 `./mvnw spring-boot:run`을 실행합니다.
터미널 2에서 기존 DB 환경변수와 SPRING_PROFILES_ACTIVE=db를 준비해 backend를 실행합니다.
MARKET_ENGINE_URL 기본값은 http://localhost:8081이며 컨테이너에서는 http://market-engine:8081입니다.

develop의 기본 Compose가 있는 작업 공간에서는 저장소 루트에서:

```bash
docker compose -f docker-compose.yml -f compose.market-engine.yml up --build
```

기존 frontend/backend/mysql에 market-engine을 추가하고 백엔드 DB 프로필·주소·엔진 주소를 설정합니다.
엔진은 호스트 포트를 공개하지 않습니다. DB 계정/권한과 종목 데이터는 기존 초기화 절차로 준비합니다.
기본 Compose·DB 팀 파일은 변경하지 않았습니다. 현재 feature/backend에는 기본 Compose가 없어 develop 통합 파일이 필요합니다.

## 오류

| HTTP | code | 의미 |
|---|---|---|
| 400 | INVALID_MONTH | JSON·월 형식/범위 오류 |
| 400 | INVALID_GAME_ID | UUID 형식 오류 |
| 404 | GAME_NOT_FOUND | 없는 게임 |
| 409 | MONTH_MISMATCH | 저장된 월과 불일치 |
| 409 | AUGMENT_REQUIRED | 이번 달 증강 선택이 남아 있음 |
| 409 | GAME_FINISHED | 종료된 게임 또는 12월 이후 진행 |
| 500 | GAME_STATE_INVALID / INVALID_GAME_STATE | 저장 버전·월·가격 이력 오류 |
| 502 | INVALID_MARKET_RESPONSE | 엔진 응답의 버전·월·가격 목록 오류 |
| 503 | MARKET_ENGINE_UNAVAILABLE | 엔진 통신·시간 초과·HTTP/JSON 해석 오류 |
| 503 | DATABASE_UNAVAILABLE | DB 접근 또는 트랜잭션 시작 실패 |

오류 본문은 기존 `{code,message}`입니다. 추가 필드는 [연동 문서](special-event-chain-api.md)를 확인하세요.

## 검증

```bash
cd market-engine
./mvnw --batch-mode --no-transfer-progress -DfailIfNoTests=true verify
cd ../backend
./mvnw --batch-mode --no-transfer-progress -DfailIfNoTests=true -Pmysql-integration verify
```

엔진 고정 벡터·순서 독립성·입력 검증, 월 진행 규칙, 실제 MySQL 저장·동시 요청·장애 시 미변경을 검증합니다.
자동 통합 테스트는 HTTP 엔진 스텁을 사용합니다. 실제 엔진 컨테이너와의 호출 검증은 별도로 수행합니다.
