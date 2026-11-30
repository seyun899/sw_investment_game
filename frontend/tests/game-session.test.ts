import assert from 'node:assert/strict'
import { test } from 'node:test'
import { acknowledgeSettlement, advanceGameMonth, GameActionError, getGameSession, MissingGameError, submitTrade } from '../src/services/games.ts'
import { createGameMainState, gameMainReducer } from '../src/pages/Game-main/gameMainState.ts'
import { getGameSummary, getPortfolioHoldings } from '../src/utils/gameCalculations.ts'

const id = '11111111-2222-4333-8444-555555555555'
const holding = { assetId: '78', quantity: 2, averagePrice: 120, valuation: 260, profit: 20, returnRate: 8.33, allocation: 2.54 }
const snapshot = {
  gameId: id, status: 'PLAYING', currentMonth: 3, totalMonths: 12, cash: 9970, initialCash: 10000,
  assets: [{ id: '78', symbol: 'OTHR', name: '서버 종목', category: '새 분류', price: 130, changeRate: 8.33 }],
  histories: { '78': [{ month: 1, price: 120 }, { month: 2, price: 120 }, { month: 3, price: 130 }] },
  trades: [{ id: 't1', assetId: '78', month: 2, side: 'buy', quantity: 2, price: 120, totalAmount: 240 }],
  positions: { '78': { quantity: 2, averagePrice: 120 } },
  portfolio: { cash: 9970, totalAssets: 10230, holdingsValue: 260, holdingsProfit: 20, cashAllocation: 97.46, returnRate: 2.3, holdings: [holding] },
  marketEvent: { eventId: 'alien-visit', title: '시장 뉴스', description: '이번 달 소식', countdown: '3개월' },
  eventHistory: [{ eventId: 'alien-visit', month: 2 }, { eventId: 'alien-visit', month: 3 }],
}

test('새 게임은 본문 없이 한 번 생성하고 UUID 조회는 서버의 진행 기록을 복원한다', async context => {
  const signal = new AbortController().signal
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(snapshot))
  const created = await getGameSession()
  assert.equal(created.gameId, id)
  const restored = await getGameSession(id, signal)
  const requests = fetch.mock.calls.map(({ arguments: args }) => args as unknown as [string, RequestInit])
  assert.deepEqual(requests.map(([url, options]) => [url, options.method, options.body]), [
    ['/api/games', 'POST', undefined], [`/api/games/${id}`, 'GET', undefined],
  ])
  assert.equal(requests[1][1].signal, signal)
  const { game, ui } = createGameMainState(restored.game)
  assert.equal(ui.selectedAssetId, '78')
  assert.deepEqual(game.assets[0].trend, [120, 120, 130])
  assert.equal(game.discoveredEvents['alien-visit'], 2)
  assert.equal(game.currentMonth, 3)
  assert.deepEqual(game.trades, snapshot.trades)
  assert.deepEqual(game.positions, snapshot.positions)
  assert.equal(getGameSummary(game).cashAllocation, 97.46)
  assert.deepEqual(getPortfolioHoldings(game), [holding])
})

test('잘못된 주소와 삭제된 게임을 구분하고 서버 오류 후 게임을 자동 생성하지 않는다', async context => {
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json({ code: 'GAME_NOT_FOUND' }, { status: 404 }))
  await assert.rejects(getGameSession('invalid'), MissingGameError)
  assert.equal(fetch.mock.callCount(), 0)
  await assert.rejects(getGameSession(id), MissingGameError)
  fetch.mock.mockImplementation(async () => new Response(null, { status: 503 }))
  await assert.rejects(getGameSession(id), /불러오지 못했습니다/)
  fetch.mock.mockImplementation(async () => Response.json({ ...snapshot, gameId: '00000000-0000-0000-0000-000000000000' }))
  await assert.rejects(getGameSession(id), /응답/)
  assert.equal(fetch.mock.callCount(), 3)
})

test('주문에는 서버 종목 ID·방향·정수 수량만 보내고 반환된 상태와 기존 화면 선택을 사용한다', async context => {
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(snapshot))
  for (const side of ['buy', 'sell'] as const) {
    const session = await submitTrade(id, '78', side, 2)
    const [url, options] = fetch.mock.calls.at(-1)!.arguments as unknown as [string, RequestInit]
    assert.equal(url, `/api/games/${id}/trades`)
    assert.equal(options.method, 'POST')
    assert.equal(new Headers(options.headers).get('Content-Type'), 'application/json')
    assert.deepEqual(JSON.parse(String(options.body)), { assetId: '78', side, quantity: 2 })
    const state = createGameMainState({ ...session.game, cash: 0, trades: [], pendingEventId: 'general-ai' })
    const next = gameMainReducer(state, { type: 'serverResult', game: session.game, feedback: { kind: 'success', message: '체결' } })
    assert.equal(next.game.cash, snapshot.cash)
    assert.deepEqual(next.game.trades, snapshot.trades)
    assert.deepEqual(next.game.portfolio, snapshot.portfolio)
    assert.equal(next.game.pendingEventId, 'general-ai')
    assert.deepEqual(next.ui, state.ui)
  }
})

test('서버 거절 사유를 보존하고 응답이 유실돼도 주문을 반복 전송하지 않는다', async context => {
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json({ message: '잔액이 부족합니다.' }, { status: 409 }))
  await assert.rejects(submitTrade(id, '78', 'buy', 2), error => error instanceof GameActionError && error.message === '잔액이 부족합니다.')
  fetch.mock.mockImplementation(async () => { throw new TypeError('Failed to fetch') })
  await assert.rejects(submitTrade(id, '78', 'sell', 1), TypeError)
  assert.equal(fetch.mock.callCount(), 2)
})

test('월 진행은 현재 월만 보내고 응답의 가격 이력·포트폴리오·발견한 뉴스로 갱신한다', async context => {
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(snapshot))
  const { game } = await advanceGameMonth(id, 2)
  const [url, options] = fetch.mock.calls[0].arguments as unknown as [string, RequestInit]
  assert.equal(url, `/api/games/${id}/months/next`)
  assert.equal(options.method, 'POST')
  assert.deepEqual(JSON.parse(String(options.body)), { currentMonth: 2 })
  const state = createGameMainState({ ...game, currentMonth: 2, pendingEventId: 'general-ai' })
  const next = gameMainReducer(state, { type: 'serverResult', game, feedback: null })
  assert.equal(next.game.currentMonth, 3)
  assert.deepEqual(next.game.histories, snapshot.histories)
  assert.deepEqual(next.game.portfolio, snapshot.portfolio)
  assert.equal(next.game.discoveredEvents['alien-visit'], 2)
  assert.equal(next.game.pendingEventId, null)
  assert.equal(next.ui, state.ui)
})

test('월 불일치와 엔진 오류는 원인을 전달하고 잘못된 월 응답도 재전송하지 않는다', async context => {
  const conflict = { code: 'MONTH_MISMATCH', message: '이미 월이 변경되었습니다.' }
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(conflict, { status: 409 }))
  await assert.rejects(advanceGameMonth(id, 2), e => e instanceof GameActionError && e.message === conflict.message)
  fetch.mock.mockImplementation(async () => Response.json({ code: 'MARKET_ENGINE_UNAVAILABLE', message: '가격 계산 실패' }, { status: 503 }))
  await assert.rejects(advanceGameMonth(id, 2), /가격 계산 실패/)
  fetch.mock.mockImplementation(async () => Response.json(snapshot))
  await assert.rejects(advanceGameMonth(id, 1), /진행된 월/)
  assert.equal(fetch.mock.callCount(), 3)
})

test('서버 정산 기록이 있는 월 건너뛰기를 수용하고 정산 확인 결과를 반영한다', async context => {
  const report = { id: 'report-1', fromMonth: 1, toMonth: 3, totalChange: 230 }
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json({ ...snapshot, pendingSettlement: report }))
  const advanced = await advanceGameMonth(id, 1)
  assert.deepEqual(advanced.game.pendingSettlement, report)
  fetch.mock.mockImplementation(async () => Response.json({ ...snapshot, pendingSettlement: null }))
  const confirmed = await acknowledgeSettlement(id, report.id)
  assert.equal(confirmed.game.pendingSettlement, null)
  const [url, options] = fetch.mock.calls[1].arguments as unknown as [string, RequestInit]
  assert.equal(url, `/api/games/${id}/settlements/report-1/ack`)
  assert.equal(options.method, 'POST')
  assert.equal(fetch.mock.callCount(), 2)
})
