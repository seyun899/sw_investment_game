# 게임 결과 제출

게임이 12월에 도달해 `FINISHED`가 되면 프론트에서 닉네임을 입력받아 한 번 제출합니다. 백엔드는 저장된 현금, 보유 수량, 12월 종가로 최종 총자산과 수익률을 계산합니다. [포트폴리오 계산 기준](game-api.md#포트폴리오-평가)

## POST /api/games/{gameId}/result

```json
{"nickname":"별 투자자"}
```

`nickname`은 JSON 문자열입니다. 앞뒤 공백을 제거한 값이 1~50자여야 하며, 길이는 유니코드 코드 포인트로 셉니다. 내부 공백과 이모지는 허용하고, 줄바꿈과 제어 문자는 거부합니다. 요청에 점수 필드를 보내도 서버가 계산한 값을 사용합니다.

처음 등록하면 HTTP 201과 다음 형태의 결과를 반환합니다. 금액은 원 단위 정수, 수익률은 퍼센트 단위입니다.

```json
{
  "gameId": "00000000-0000-4000-8000-000000000001",
  "nickname": "별 투자자",
  "totalAssets": 11000000,
  "returnRate": 10.00
}
```

같은 게임의 재제출은 닉네임이 같아도 HTTP 409와 `RESULT_ALREADY_SUBMITTED`를 반환합니다. 응답 유실 후 재시도에서 이 코드를 받으면 해당 게임의 결과는 이미 등록된 상태입니다.

## 저장 및 오류

백엔드는 거래·월 진행과 같은 게임 행을 잠그고 하나의 트랜잭션에서 상태 확인, 점수 계산, 결과 저장을 수행합니다. DB 팀의 `vw_leaderboard` 뷰에 INSERT하며 `leaderboard.game_id`의 UNIQUE 제약이 동시 제출을 포함해 게임당 기록을 하나로 제한합니다.

| HTTP | code | 처리 기준 |
|---|---|---|
| 400 | INVALID_NICKNAME | 본문이나 닉네임 형식·길이 오류 |
| 400 | INVALID_GAME_ID | UUID 형식 오류 |
| 404 | GAME_NOT_FOUND | 존재하지 않는 게임 |
| 409 | GAME_NOT_FINISHED | 12월 종료 전 제출 |
| 409 | RESULT_ALREADY_SUBMITTED | 이미 결과가 등록된 게임 |
| 422 | RESULT_OUT_OF_RANGE | 최종 자산 또는 수익률이 DB 컬럼의 범위를 초과 |
| 500 | GAME_STATE_INVALID | 지원하지 않는 저장 형식 |
| 503 | DATABASE_UNAVAILABLE | DB 접근 실패 |

현재 DB의 `final_price`는 signed INT(최대 2,147,483,647원), `annual_return`은 DECIMAL(7,2)(절댓값 최대 99,999.99%)입니다. 범위를 초과한 게임도 최종 포트폴리오 조회가 가능하며 제출 시에는 422를 반환하고 기록 생성을 취소합니다.
