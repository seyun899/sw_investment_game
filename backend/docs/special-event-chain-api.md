# 뉴스 및 특수 이벤트 API

기준: `develop`의 `d54e4df`에서 생성한 `feature/special-event-chain`. 기존 게임 생성·조회·거래·결과 제출 URL은 유지합니다.

## 턴 진행 계약

- 1월은 증강 없이 거래합니다. 기존 규칙대로 12월 진입 시 종료되므로 실제 투자 가능한 달은 1~11월입니다.
- `POST /api/games/{id}/months/next`에 `{"currentMonth":1}`을 보내면 1월 종료와 2월 진입을 처리합니다.
- 퀘스트 완료 상태 동기화 → 결산 → 선택한 일반/퀘스트 이벤트(증강)·돌발 효과 → 뉴스 발견 → 뉴스 특수 사건 → 스냅샷 → 강제 경과 월 결산 → 해금된 퀘스트 카드를 포함한 다음 턴의 이벤트 3개 제공 순서입니다. 별도의 퀘스트 자동 발생 추첨은 없습니다.
- 뉴스·돌발·특수 사건의 월은 **종료하는 월**, 가격 이력과 수익률 스냅샷은 **새로 진입하는 월**입니다.
- `pendingAugments`가 있으면 거래와 월 종료는 `409 AUGMENT_REQUIRED`입니다. 단순 조회와 탭 전환은 상태를 바꾸지 않습니다.
- 12월 진입 직전 턴의 뉴스·돌발·특수 효과를 모두 반영한 후 종료합니다. 종료된 12월에는 새 증강이나 이벤트를 생성하지 않습니다.

## 일반 이벤트(증강) 선택

일반 이벤트와 증강은 같은 선택입니다. 기존 23종과 완료한 퀘스트로 해금된 카드를 같은 풀에 넣어, 아직 기록하지 않은 이벤트 3종을 제시합니다. 모두 같은 추첨을 사용하고 조회 시 재추첨하지 않습니다. API의 `pendingAugments`·`activeAugments`·URL 이름은 호환을 위해 유지합니다.

```http
POST /api/games/{id}/augments/select
Content-Type: application/json

{"currentMonth":2,"selectedAugmentId":"alien-cure"}
```

전체 `GameResponse`를 반환하고 **2월을 유지**합니다. 선택 시 같은 ID·등급·설명·효과를 `marketEvent`와 `eventHistory`에 기록하고, `activeAugments`에 효과를 보관합니다. 선택 자체는 가격·이력·월을 바꾸지 않습니다. 선택한 이벤트의 산업별 효과는 그 턴 종료 결산에 1회 적용한 뒤 만료됩니다. 미선택 카드나 별도의 자동 이벤트 효과는 적용하지 않습니다.

선택지와 활성 효과는 같은 `normalEvent` 스냅샷을 포함합니다.

```json
{
  "id":"alien-cure", "title":"희귀 외계 감염 치료제 승인",
  "description":"희귀 외계 감염병 치료제가 승인됐습니다. 최초 치료제의 개발과 생산을 맡은 바이오 기업에 대한 기대가 높아집니다.",
  "effectType":"NORMAL_EVENT", "targetCategory":null, "value":0, "durationMonths":1,
  "normalEvent":{
    "id":"alien-cure", "grade":3, "title":"희귀 외계 감염 치료제 승인",
    "description":"희귀 외계 감염병 치료제가 승인됐습니다. 최초 치료제의 개발과 생산을 맡은 바이오 기업에 대한 기대가 높아집니다.",
    "effects":[{"category":"바이오","rate":0.05}]
  }
}
```

활성 효과에는 `durationMonths` 대신 `remainingMonths`가 있습니다. `value=0`은 일반 이벤트의 효과가 없다는 의미가 아니며, 실제 효과는 `normalEvent.effects`입니다. 프론트는 ID로 이미지 자산만 찾고, 표시하는 제목·등급·효과와 계산은 서버가 제공한 스냅샷을 사용합니다. `eventHistory.month`는 일반 이벤트를 **선택한 월**입니다.

같은 선택을 재전송하면 `400 INVALID_AUGMENT`, 다른 월의 요청은 `409 MONTH_MISMATCH`, 종료 게임은 `409 GAME_FINISHED`입니다. 행 잠금은 거래·월 진행과 동일합니다. 이전 클라이언트 호환을 위해 `months/next`의 `selectedAugmentId`도 같은 월의 선택으로 처리하지만 신규 클라이언트는 전용 API를 사용하세요. 선택 요청은 월을 종료하지 않습니다.

## 퀘스트 이벤트 카드

1차 목표 완료 후 해금된 `q01`~`q06` 6종은 일반 이벤트와 같은 3개 선택지에 섞입니다. 선택·저장·결산 API도 같습니다. `normalEvent.questEvent=true`이면 카드의 이벤트 증강 문구 위에 **퀘스트**를 표시하고, 전용 이미지를 사용합니다. `normalEvent.cashDelta`는 선택 시가 아니라 턴 종료 결산 시 1회 지급하는 지원금이며 카드에 따라 200000~500000입니다. 일반 카드의 두 값은 false·0이며 이전 스냅샷에서 누락되면 같은 값으로 해석합니다. 별도 자동 추첨이나 특수 이벤트 알림은 없습니다. [완료 판정 연동과 카드 사양](../../docs/quest-events-and-balance.md)을 참조하세요.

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
- `surpriseHistory`는 기존 돌발의 이름·설명·대상·가격 비율·실제 현금 변화·종료 월을 보존합니다. `eventHistory`는 선택한 일반 이벤트 기록이며, 이전 저장의 자동 시장 이벤트 기록은 보존합니다.

## 저장 및 호환

기존 `games.progress_data` JSON에 `eventChain`을 추가합니다. 테이블·뷰·DB 권한·Market Engine 계약은 변경하지 않습니다.

저장 사실은 `discoveredNews: {ID: 최초 발견 월}`, `specialEventHistory`, `surpriseHistory`, `lastTransition`입니다. 진행도는 정의와 발견 사실에서 계산하고 중복 저장하지 않습니다. 이전 JSON에 새 필드나 증강 필드가 없으면 빈 값으로 읽습니다. `schemaVersion=1`과 기존 `newsTriggerCount`는 호환용으로 유지하지만 카운트로 뉴스를 추정하거나 사건을 발생시키지 않습니다.

`GameProgress.withTrade`, `withMonthlySnapshot`, `withTurnState`, `withPerformanceHistory`는 다른 상태를 보존합니다. 진행 중인 게임을 짧은 이전 생성자로 재생성하지 마세요.

월 비교와 `SELECT FOR UPDATE`로 중복 종료를 차단합니다. 일반·강제 결산 중 엔진 오류가 발생하면 전체 요청을 실패시키고 부분 상태를 저장하지 않습니다. 응답 유실 시 `GET /api/games/{id}`로 저장 결과를 확인하세요.

기존 별도 증강 풀에서 아직 선택하지 않은 선택지는 시드·현재 월·기록을 기준으로 새 일반 이벤트 선택지로 결정적으로 전환합니다. 조회 응답과 선택 처리에 같은 전환 함수를 사용하며 조회는 DB를 갱신하지 않습니다. 이미 선택해 적용 중이던 예전 증강은 원래 효과와 남은 기간을 유지합니다. 기존 가격·현금·도감 기록은 소급 변경하지 않습니다. 이전 클라이언트에서 보관한 예전 선택지 ID가 거절되면 게임을 다시 조회해야 합니다.

연출 읽음은 `localStorage`의 `galaxy-events:{gameId}`에 보존합니다. 확인 버튼은 연출만 닫으며 여러 사건은 차례로 표시합니다. 같은 브라우저의 새로고침에는 읽은 연출을 반복하지 않습니다. 다른 기기·브라우저의 읽음 동기화는 이번 범위에 포함하지 않습니다.

## 확장 지점

- 뉴스는 `NewsCatalog`에 ID·제목·설명·내부 가중치·최초 허용 월을 추가합니다.
- 특수 조건과 효과는 `SpecialEventCatalog` 한 곳에서 정의합니다. 일반 이벤트(증강)는 `MarketEventCatalog`, 돌발 이벤트와 공통 효과 적용은 `TurnEventCatalog`에서 관리합니다. 별도의 신규 증강 풀은 없습니다.
- 조건 개수는 목록 길이에서 계산하므로 3개 이외의 조합도 지원합니다.
- `requiredQuestId`는 미래 연동 지점이며 현재는 모두 null입니다. 퀘스트·거래 제한 시스템은 이번 범위에 포함하지 않습니다.
- 지속 특수 효과는 현재 콘텐츠에 없고, 기존 지속 증강은 `activeAugments`로 보존합니다.
