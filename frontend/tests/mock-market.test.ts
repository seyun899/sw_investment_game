import assert from 'node:assert/strict'
import { test } from 'node:test'
import { createMockMarketUpdate } from '../src/services/mockMarket.ts'
import { createInitialGameState, gameReducer } from '../src/utils/gameState.ts'
import { getGameSummary, getMarketOverview, getPortfolioHoldings } from '../src/utils/gameCalculations.ts'

test('같은 월과 가격에 대한 시연용 응답은 일관되고 입력을 변경하지 않는다', () => {
  const game = createInitialGameState()
  const before = structuredClone(game)
  assert.deepEqual(createMockMarketUpdate(game), createMockMarketUpdate(game))
  assert.deepEqual(game, before)
})

test('월 진행은 가격·전월 대비 변동률·가격 이력·시장 상황·이벤트를 함께 갱신한다', () => {
  const before = createInitialGameState()
  const update = createMockMarketUpdate(before)!
  const game = gameReducer(before, { type: 'advanceMonth', update })
  assert.equal(game.currentMonth, 2)
  assert.notDeepEqual(game.marketEvent, before.marketEvent)
  assert.notEqual(getMarketOverview(game).index, 1_000)
  assert.notEqual(getMarketOverview(game).changeRate, 0)
  for (const asset of game.assets) {
    const previous = before.assets.find((item) => item.id === asset.id)!
    assert.notEqual(asset.price, previous.price)
    assert.equal(asset.changeRate, (asset.price - previous.price) / previous.price * 100)
    assert.deepEqual(game.histories[asset.id], [{ month: 1, price: previous.price }, { month: 2, price: asset.price }])
    assert.deepEqual(asset.trend, game.histories[asset.id].map((point) => point.price))
  }
  assert.equal(before.currentMonth, 1)
  assert.equal(before.histories.cosmo.length, 1)
})

test('월 진행 후 평가손익과 총자산은 최신 가격으로 다시 계산된다', () => {
  let game = gameReducer(createInitialGameState(), { type: 'executeTrade', assetId: 'cosmo', side: 'buy', quantityInput: '20' })
  const before = structuredClone(game)
  game = gameReducer(game, { type: 'advanceMonth', update: createMockMarketUpdate(game)! })
  const holding = getPortfolioHoldings(game)[0]
  const summary = getGameSummary(game)
  assert.equal(game.cash, before.cash)
  assert.deepEqual(game.positions, before.positions)
  assert.deepEqual(game.trades, before.trades)
  assert.equal(holding.valuation, game.assets[0].price * 20)
  assert.equal(holding.profit, (game.assets[0].price - 84_200) * 20)
  assert.equal(summary.totalAssets, game.cash + holding.valuation)
  assert.equal(summary.returnRate, (summary.totalAssets - 10_000_000) / 10_000_000 * 100)
})

test('12개월에 도달하면 생성기와 상태 갱신 모두 추가 진행을 차단한다', () => {
  let game = createInitialGameState()
  for (let month = 2; month <= 12; month++) {
    const update = createMockMarketUpdate(game)!
    game = gameReducer(game, { type: 'advanceMonth', update })
    assert.equal(game.currentMonth, month)
    for (const asset of game.assets) {
      assert.ok(Number.isSafeInteger(asset.price) && asset.price > 0)
      assert.equal(game.histories[asset.id].length, month)
      assert.deepEqual(game.histories[asset.id].map((point) => point.month), Array.from({ length: month }, (_, index) => index + 1))
    }
  }
  assert.equal(createMockMarketUpdate(game), null)
  const invalidUpdate = { month: 13, prices: Object.fromEntries(game.assets.map((asset) => [asset.id, asset.price + 1])), event: game.marketEvent }
  assert.equal(gameReducer(game, { type: 'advanceMonth', update: invalidUpdate }), game)
})

test('중복 응답·미래 월 건너뛰기·누락 가격·비정상 가격은 전체 갱신을 차단한다', () => {
  const initial = createInitialGameState()
  const update = createMockMarketUpdate(initial)!
  const next = gameReducer(initial, { type: 'advanceMonth', update })
  assert.equal(gameReducer(next, { type: 'advanceMonth', update }), next)
  assert.equal(gameReducer(initial, { type: 'advanceMonth', update: { ...update, month: 3 } }), initial)
  for (const value of [0, -1, 1.5, NaN, Infinity, undefined]) {
    const prices = { ...update.prices, cosmo: value as number }
    assert.equal(gameReducer(initial, { type: 'advanceMonth', update: { ...update, prices } }), initial)
  }
})

test('상승·하락 순위에는 해당 방향의 실제 변동 종목만 표시한다', () => {
  const initial = createInitialGameState()
  assert.deepEqual(getMarketOverview(initial).gainers, [])
  assert.deepEqual(getMarketOverview(initial).losers, [])
  const game = gameReducer(initial, { type: 'advanceMonth', update: createMockMarketUpdate(initial)! })
  const market = getMarketOverview(game)
  assert.equal(market.gainers.length, 3)
  assert.equal(market.losers.length, 3)
  assert.ok(market.gainers.every((id) => game.assets.find((asset) => asset.id === id)!.changeRate > 0))
  assert.ok(market.losers.every((id) => game.assets.find((asset) => asset.id === id)!.changeRate < 0))
})
