import assert from 'node:assert/strict'
import { test } from 'node:test'
import { getGameSession, MissingGameError } from '../src/services/games.ts'
import { createGameMainState } from '../src/pages/Game-main/gameMainState.ts'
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
