# 게임 생성·조회 API

뉴스·특수 이벤트·증강 선택의 추가 계약은 [special-event-chain-api.md](special-event-chain-api.md)를 참조합니다. 기존 응답에 `eventChain`과 `canTrade`를 추가합니다.

## 실행 조건

- Java 21, MySQL 8.4
- DB 팀 `feature/db-schema`의 테이블·뷰·애플리케이션 계정이 먼저 준비되어야 합니다.
- 현재 호환 기준은 `feature/db-schema` 커밋 `9d0755d`입니다.
- 런타임은 `vw_games`에 SELECT/INSERT, `vw_assets`에 SELECT 권한으로 동작합니다.
- Hibernate DDL과 Spring SQL 초기화는 끕니다. 백엔드가 팀의 스키마를 생성·수정하지 않습니다.
- Flyway 마이그레이션은 이번 단계에서 실행하지 않습니다. DB 초기화 SQL과 관리 주체를 먼저 통일해야 합니다.

기본 실행은 DB 없는 헬스체크 모드입니다. 게임 API는 `db` Spring 프로필에서만 등록됩니다.
`backend/.env.example`을 로컬 `.env`로 복사하고 접속 정보를 채웁니다.
`.env`는 Git에서 제외되며 Spring Boot가 자동으로 읽지 않습니다. macOS/Linux에서는 다음처럼 명시적으로 불러옵니다.

```bash
cd backend
set -a
source .env
set +a
./mvnw spring-boot:run
```

환경변수는 `SPRING_PROFILES_ACTIVE=db`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`입니다.
기존 Compose와의 호환을 위해 사용자명·비밀번호는 `MYSQL_USER`·`MYSQL_PASSWORD`도 대체값으로 지원합니다.
컨테이너 안에서 MySQL에 접속할 때 `DB_URL`의 호스트는 `localhost`가 아니라 Compose 서비스명인 `mysql`을 사용합니다.
저장소 루트에서 팀 환경변수를 설정하고 `docker compose up --build`를 실행하면 백엔드가 DB 프로필로 MySQL과 Market Engine에 연결됩니다.

`assets`는 DB 담당자가 초기화합니다. 초기 데이터로 사용할 수 있도록 기존 프론트의 48개 종목을
`src/main/resources/db/manual/seed-assets.sql`에 준비했습니다. 적용 전 유효한 종목이 없으면
게임 생성은 HTTP 503으로 실패합니다. API가 실행 중 임의로 종목을 추가하지는 않습니다.

## 구현 기준과 종목 초기 데이터

이미 확정된 게임 규칙을 지키면서 기존 DB 스키마·권한, 프론트의 종목 데이터·화면 요구,
기존 백엔드 구현을 우선 참고합니다. 기존 기준이 없는 API 세부 규칙은 백엔드에서 정하고 이 문서에 기록합니다.
프론트의 시연용 가격 변동과 샘플 랭킹은 실제 게임 규칙으로 취급하지 않습니다.

초기 종목의 출처는 `feature/frontend` 커밋 `68c691c`의 `frontend/src/data/stocks.ts`입니다.
48개 종목, 10개 카테고리의 이름·symbol·카테고리·원 단위 초기 가격을 그대로 사용합니다.

| 프론트 필드 | DB 컬럼 | 연결 방식 |
|---|---|---|
| `symbol` | `assets.symbol` | 종목을 대응시키는 고유 코드 |
| `name` | `assets.asset_name` | 이름 그대로 사용 |
| `category` | `assets.category` | 카테고리 그대로 사용 |
| `price` | `assets.initial_price` | 초기 가격 그대로 사용 |
| `id` (예: `cosmo`) | `assets.id` | DB가 숫자 ID 생성. 프론트 ID는 SQL에 저장하지 않음 |

Compose는 빈 MySQL 볼륨을 처음 준비할 때 스키마, 기본 데이터, 종목, 뷰, 계정 순으로 SQL을 실행합니다. 기존 DB에 누락된 종목을 추가하려면 `assets`의 SELECT/INSERT 권한이 있는 계정으로 수동 실행합니다.
다음은 `backend/`에서 실행하는 예시이며 `DB_INIT_USER`를 담당 계정명으로 바꿉니다.
런타임 애플리케이션 계정은 종목 읽기 권한만 유지합니다.

```bash
mysql --default-character-set=utf8mb4 --host=127.0.0.1 --user=DB_INIT_USER --password project_db < src/main/resources/db/manual/seed-assets.sql
```

- 같은 `symbol`이 이미 있으면 해당 행의 ID·이름·가격·변동률을 유지하고 없는 종목만 추가합니다.
- 다시 실행해도 종목이 중복되지 않습니다. 목록 밖의 기존 종목도 삭제하지 않습니다.
- 초기 데이터는 변경 이력을 추적할 수 있도록 출처 커밋을 고정했습니다. 이후 프론트 변경을 자동으로 덮어쓰지 않습니다.
- 새 종목의 최소·최대 변동률은 종목 SQL의 값을 사용합니다. 이미 들어 있는 종목의 변동률을 변경하려면 별도 데이터 갱신이 필요합니다.

## 회원가입과 로그인

| 요청 | JSON 필드 | 성공 응답 |
|---|---|---|
| `POST /api/auth/register` | `username`, `password`, `playerName` | 200, 가입한 계정의 토큰 |
| `POST /api/auth/login` | `username`, `password` | 200, 로그인한 계정의 토큰 |

두 응답 모두 `accessToken`, `tokenType`(Bearer), `expiresIn`(초), `userId`, `username`, `playerName`을 포함합니다. 이미 사용 중인 아이디로 가입하면 409, 아이디나 비밀번호가 틀리면 401을 반환합니다.

## POST /api/games

요청 본문은 필요 없습니다. UUID·시드·월·현금은 서버가 생성합니다.
회원은 게임 생성부터 조회·거래·단타·월 진행·결산·결과 제출까지 모든 게임 요청에 `Authorization: Bearer <accessToken>`을 보냅니다. 자격 증명을 생략하면 게스트 게임을 생성합니다. 회원 게임을 게스트나 다른 계정으로 열면 403을 반환합니다.

```bash
curl -i -X POST http://localhost:8080/api/games
```

성공 시 HTTP 201과 `Location: /api/games/{gameId}`를 반환합니다.
다음은 DB에 종목 한 개가 있다고 가정한 응답 예시입니다.

```json
{
  "gameId": "00000000-0000-4000-8000-000000000001",
  "currentMonth": 1,
  "totalMonths": 12,
  "initialCash": 10000000,
  "cash": 10000000,
  "status": "PLAYING",
  "assets": [
    {"id":"1","symbol":"TEST","name":"테스트 종목","category":"기술","price":10000,"changeRate":0}
  ],
  "positions": {},
  "histories": {"1":[{"month":1,"price":10000}]},
  "trades": [],
  "portfolio": {
    "cash": 10000000, "holdingsValue": 0, "totalAssets": 10000000,
    "returnRate": 0.00, "holdingsProfit": 0, "cashAllocation": 100.00, "holdings": []
  }
}
```

게임 생성은 트랜잭션 안에서 처리합니다. 종목 기본 가격을 게임별 상태로 복사하며
보유분·거래는 비워두고 1월 가격 이력을 생성합니다.
시작 가격을 시드로 변동시키거나 이벤트를 발생시키는 기능은 아직 없습니다.

## GET /api/games/{gameId}

```bash
curl http://localhost:8080/api/games/00000000-0000-4000-8000-000000000001
```

저장된 게임 상태를 HTTP 200으로 반환합니다. 응답 형태는 생성 응답과 동일합니다.
프론트는 생성 응답의 `gameId`를 보관했다가 이 API로 게임을 복원할 수 있습니다.

## 포트폴리오 평가

게임 생성·조회·거래·월 진행의 성공 응답에는 모두 `portfolio`가 있습니다. 백엔드는 응답에 담는 게임의 현금, 보유 수량, 평균 매입가, 현재가로 평가합니다. 기존 게임도 조회할 때 같은 방식으로 계산합니다.

예를 들어 10,000원에 2주를 매수하고 다음 달 가격이 11,000원이 되면 다음 값을 받습니다.

```json
{
  "cash": 9980000,
  "holdingsValue": 22000,
  "totalAssets": 10002000,
  "returnRate": 0.02,
  "holdingsProfit": 2000,
  "cashAllocation": 99.78,
  "holdings": [
    {"assetId":"1","quantity":2,"averagePrice":10000,"valuation":22000,"profit":2000,"returnRate":10.00,"allocation":0.22}
  ]
}
```

| 필드 | 계산 기준 |
|---|---|
| `cash` | 게임 응답의 `cash`와 같은 원 단위 현금 잔액 |
| `holdingsValue`, `totalAssets` | 보유 종목 평가액의 합, 현금과 평가액을 더한 총자산 |
| `returnRate` | (총자산 − 초기 현금) ÷ 초기 현금 × 100. 매도해 확정한 손익도 포함 |
| `holdingsProfit` | 현재 보유 중인 종목의 원 단위 평가손익 합계 |
| `cashAllocation` | 현금 ÷ 총자산 × 100 |
| `holdings[]` | 게임 종목 목록 순서의 보유분. `assetId`로 종목과 연결하며 전량 매도하면 목록에서 빠짐 |
| `holdings[].quantity`, `averagePrice` | 보유 수량과 가중 평균 매입가 |
| `holdings[].valuation`, `profit` | 현재가 × 수량, (현재가 − 평균 매입가) × 수량 |
| `holdings[].returnRate`, `allocation` | (현재가 − 평균 매입가) ÷ 평균 매입가 × 100, 종목 평가액 ÷ 총자산 × 100 |

평균 매입가의 소수부를 유지한 채 계산하고 종목별 평가손익은 원 단위, 수익률·비중은 퍼센트 단위 소수 둘째 자리로 반올림합니다(HALF_UP). 비중은 각각 반올림하므로 합계에 0.01%p 등의 차이가 날 수 있습니다. 총자산이 0이면 비중은 0입니다. 12월 종료 응답의 `totalAssets`와 `returnRate`가 해당 게임의 최종 평가 결과입니다.

## 저장 형식과 프론트 연동

- `games.id`는 UUID의 16바이트 값이며 MySQL의 `BINARY(16)`에 저장됩니다.
- 시드는 signed `BIGINT`이며 API 응답에 노출하지 않습니다.
- `progress_data`에는 `schemaVersion: 1`과 응답의 초기 게임 데이터가 저장됩니다. UUID와 시드는 JSON에 중복 저장하지 않습니다.
- 조회 시 지원하지 않는 저장 버전을 자동으로 재해석하지 않고 오류를 반환합니다.
- 금액·가격은 원 단위 정수입니다. 변동률은 퍼센트 단위이며 초기값은 0입니다.
- 종목 `id`는 DB 정수 ID의 문자열 표현(`"1"`)입니다. 기존 프론트의 `"cosmo"` 같은 ID와 다르므로
  프론트의 상태·상세 설명·이벤트 데이터는 `symbol`을 이용한 대응 또는 API 어댑터가 필요합니다.
- 탭·입력창·선택 종목·피드백은 프론트 UI 상태이며 DB에 저장하지 않습니다.
- `marketEvent`, `pendingEventId`, `discoveredEvents`, 업적·랭킹은 이번 응답에 포함하지 않습니다.
- 게임 생성 API의 완료 범위는 초기 상태 저장·복원입니다. 매수·매도는 [trades-api.md](trades-api.md)를 따릅니다.
  [월 진행 및 12월 종료](monthly-api.md) 후에는 닉네임과 함께 [게임 결과를 제출](result-api.md)할 수 있습니다.

## 오류

오류 본문은 `{"code":"...","message":"..."}` 형태입니다.

| HTTP | code | 의미 |
|---|---|---|
| 400 | INVALID_GAME_ID | UUID 형식 오류 |
| 404 | GAME_NOT_FOUND | 저장된 게임 없음 |
| 503 | ASSET_CATALOG_UNAVAILABLE | 종목 데이터가 없거나 초기 가격 등 설정이 잘못됨 |
| 503 | DATABASE_UNAVAILABLE | DB 접근 실패. 상세 접속 정보는 응답에 포함하지 않음 |
| 500 | GAME_STATE_INVALID | 지원하지 않는 저장 버전 또는 빈 진행 데이터 |

## 검증

일반 테스트와 패키징:

```bash
./mvnw --batch-mode --no-transfer-progress verify
```

MySQL 통합 테스트까지 실행(Docker 엔진 필요):

```bash
./mvnw --batch-mode --no-transfer-progress -Pmysql-integration verify
```

Testcontainers가 임시 MySQL 8.4를 만들고 테스트 후 정리합니다.
로컬 또는 공유 DB에는 접속하지 않습니다. 테스트 계정은 뷰 권한만 가지며 기본 테이블 직접 접근도 차단되는지 검증합니다.
수동 종목 SQL로 48개 종목을 넣어 게임을 생성하고, 재실행 시 기존 데이터가 보존되는지도 검증합니다.
CI의 `backend-tests`도 MySQL 통합 테스트를 포함합니다. 테스트의 접속 정보는 일회용 DB 전용이며
공유 DB 비밀번호가 필요하지 않습니다. 향후 공유 환경을 사용하는 CI에는 GitHub Actions Secrets로 비밀번호를 주입합니다.
