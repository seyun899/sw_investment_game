# 뉴스 및 특수 이벤트 API

기준: `develop`의 `d54e4df`에서 생성한 `feature/special-event-chain`. 기존 게임 생성·조회·거래·결과 제출 URL은 유지합니다.

## 턴 진행 계약

- 1월은 증강 없이 거래합니다. 기존 규칙대로 12월 진입 시 종료되므로 실제 투자 가능한 달은 1~11월입니다.
- `POST /api/games/{id}/months/next`에 `{"currentMonth":1}`을 보내면 1월 종료와 2월 진입을 처리합니다.
- 결산 → 기존 시장 이벤트 → 돌발·증강 효과 → 뉴스 발견 → 특수 효과 → 스냅샷 → 강제 경과 월 결산 → 다음 플레이 가능한 달의 증강 3개 제공 순서입니다.
- 뉴스·돌발·특수 사건의 월은 **종료하는 월**, 가격 이력과 수익률 스냅샷은 **새로 진입하는 월**입니다.
- `pendingAugments`가 있으면 거래와 월 종료는 `409 AUGMENT_REQUIRED`입니다. 단순 조회와 탭 전환은 상태를 바꾸지 않습니다.
- 12월 진입 직전 턴의 뉴스·돌발·특수 효과를 모두 반영한 후 종료합니다. 종료된 12월에는 새 증강이나 이벤트를 생성하지 않습니다.

## 증강 선택

```http
POST /api/games/{id}/augments/select
Content-Type: application/json

{"currentMonth":2,"selectedAugmentId":"aug-market-wind"}
```

전체 `GameResponse`를 반환하고 **2월을 유지**합니다. 현금형은 즉시 지급하고 기간형은 해당 달의 종료 결산부터 적용한 후 기간을 차감합니다. 2회 효과에는 강제 경과 월의 결산도 포함됩니다.

같은 선택을 재전송하면 `400 INVALID_AUGMENT`, 다른 월의 요청은 `409 MONTH_MISMATCH`, 종료 게임은 `409 GAME_FINISHED`입니다. 행 잠금은 거래·월 진행과 동일합니다. 이전 클라이언트 호환을 위해 `months/next`의 `selectedAugmentId`도 같은 월의 선택으로 처리하지만 신규 클라이언트는 전용 API를 사용하세요. 선택 요청은 월을 종료하지 않습니다.

## 응답 추가 필드

```json
{
  "canTrade": false,
  "eventChain": {
    "news": [
      {"id":"n01","title":"소행성 궤도 오차 관측","description":"관측소가 소행성 군집의 예측 경로와 실제 위치 사이의 오차를 보고했습니다.","discoveredMonth":1},
      {"id":"n02","title":null,"description":null,"discoveredMonth":null}
    ],
    "chains": [
      {"id":"s01","requiredNewsIds":["n01","n02","n03"],"discoveredCount":1,"title":null,"description":null,"occurrence":null}
    ],
    "surpriseHistory": [],
    "lastTransition": {"fromMonth":1,"toMonth":2,"extraMonthsSkipped":0}
  }
}
```

일부만 발췌한 예시입니다. 실제 응답은 전체 관계도를 제공합니다. 미발견 뉴스와 미발생 사건의 이름·설명·효과는 서버에서 가립니다. 뉴스 가중치와 내부 퀘스트 조건도 보내지 않습니다. 프론트에는 카탈로그나 관계 목록을 복제하지 않습니다.

발생한 체인의 `occurrence`:

```json
{
  "eventId":"s01", "month":4, "newsIds":["n01","n02","n03"],
  "effects":[{"category":"전체","rate":-0.06}],
  "cashDelta":0, "extraMonthsSkipped":1,
  "priceChanges":[{"assetId":"1","before":10000,"after":9400}]
}
```

- `rate=-0.06`은 -6%입니다. 기존 고정 범위 종목(`minChangeRate == maxChangeRate`)은 가격 효과를 받지 않습니다.
- `effects`는 적용한 규칙이고 `priceChanges`는 실제 가격이 변한 종목만 담습니다. 원 단위 HALF_UP, 최저 1원입니다.
- 현금과 경과 월은 실제 적용값입니다. 11월 종료에는 12월 제한 때문에 추가 경과가 0입니다.
- 동시 사건은 s01~s08 순서로 적용합니다. 사건은 게임당 한 번이며 뉴스는 소비하지 않습니다.
- 강제 경과는 종료 요청당 최대 1개월입니다. 해당 달도 엔진 계산·가격 이력·수익률·증강 기간 차감을 수행하지만 뉴스·돌발·시장 이벤트·특수 판정·증강 선택은 하지 않습니다.
- `lastTransition`은 마지막 완료된 월 진행입니다. 거래·선택·조회로 바뀌지 않습니다. 프론트는 `toMonth = fromMonth + 1 + extraMonthsSkipped`와 같은 종료 월의 사건 기록을 함께 검증합니다.
- `surpriseHistory`는 기존 돌발의 이름·설명·대상·가격 비율·실제 현금 변화·종료 월을 보존합니다. 기존 `eventHistory`는 시장 이벤트 기록입니다.

## 저장 및 호환

기존 `games.progress_data` JSON에 `eventChain`을 추가합니다. 테이블·뷰·DB 권한·Market Engine 계약은 변경하지 않습니다.

저장 사실은 `discoveredNews: {ID: 최초 발견 월}`, `specialEventHistory`, `surpriseHistory`, `lastTransition`입니다. 진행도는 정의와 발견 사실에서 계산하고 중복 저장하지 않습니다. 이전 JSON에 새 필드나 증강 필드가 없으면 빈 값으로 읽습니다. `schemaVersion=1`과 기존 `newsTriggerCount`는 호환용으로 유지하지만 카운트로 뉴스를 추정하거나 사건을 발생시키지 않습니다.

`GameProgress.withTrade`, `withMonthlySnapshot`, `withTurnState`, `withPerformanceHistory`는 다른 상태를 보존합니다. 진행 중인 게임을 짧은 이전 생성자로 재생성하지 마세요.

월 비교와 `SELECT FOR UPDATE`로 중복 종료를 차단합니다. 일반·강제 결산 중 엔진 오류가 발생하면 전체 요청을 실패시키고 부분 상태를 저장하지 않습니다. 응답 유실 시 `GET /api/games/{id}`로 저장 결과를 확인하세요.

연출 읽음은 `localStorage`의 `galaxy-events:{gameId}`에 보존합니다. 확인 버튼은 연출만 닫으며 여러 사건은 차례로 표시합니다. 같은 브라우저의 새로고침에는 읽은 연출을 반복하지 않습니다. 다른 기기·브라우저의 읽음 동기화는 이번 범위에 포함하지 않습니다.

## 확장 지점

- 뉴스는 `NewsCatalog`에 ID·제목·설명·내부 가중치·최초 허용 월을 추가합니다.
- 특수 조건과 효과는 `SpecialEventCatalog` 한 곳에서 정의합니다. 일반·돌발은 `TurnEventCatalog`, 기존 시장 이벤트는 `MarketEventCatalog`에 남깁니다.
- 조건 개수는 목록 길이에서 계산하므로 3개 이외의 조합도 지원합니다.
- `requiredQuestId`는 미래 연동 지점이며 현재는 모두 null입니다. 퀘스트·거래 제한 시스템은 이번 범위에 포함하지 않습니다.
- 지속 특수 효과는 현재 콘텐츠에 없고, 기존 지속 증강은 `activeAugments`로 보존합니다.
