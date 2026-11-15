import assert from 'node:assert/strict'
import { test } from 'node:test'
import type { GameState, TradeSide } from '../src/types/game.ts'
import { createInitialGameState, gameReducer } from '../src/utils/gameState.ts'
import { getAvailableQuantity, getGameSummary, getPortfolioHoldings } from '../src/utils/gameCalculations.ts'
import { getTradeEstimate } from '../src/utils/gameTransactions.ts'

function trade(game: GameState, side: TradeSide, quantityInput: string, assetId: string | null = 'cosmo') {
  return gameReducer(game, { type: 'executeTrade', side, quantityInput, assetId })
}

function withPrice(game: GameState, assetId: string, price: number): GameState {
  return { ...game, assets: game.assets.map((asset) => asset.id === assetId ? { ...asset, price } : asset) }
}

function close(actual: number, expected: number) {
  assert.ok(Math.abs(actual - expected) < 1e-7, `${actual} != ${expected}`)
}

test('1개월·현금 1,000만 원·보유분과 거래 없음으로 시작한다', () => {
  const game = createInitialGameState()
  assert.equal(game.currentMonth, 1)
  assert.equal(game.totalMonths, 12)
  assert.equal(game.cash, 10_000_000)
  assert.deepEqual(game.positions, {})
  assert.deepEqual(game.trades, [])
  assert.deepEqual(getPortfolioHoldings(game), [])
  assert.deepEqual(getGameSummary(game), {
    currentMonth: 1, totalMonths: 12, initialCash: 10_000_000,
    cash: 10_000_000, holdingsValue: 0, totalAssets: 10_000_000,
    returnRate: 0, holdingsProfit: 0, cashAllocation: 100,
  })
  assert.ok(game.assets.every((asset) => asset.changeRate === 0 && asset.trend.length === 1))
  assert.ok(Object.values(game.histories).every((history) => history.length === 1 && history[0].month === 1))
})

test('정상 매수는 현금과 보유 수량을 갱신하고 거래 시점의 가격·총금액·월을 기록한다', () => {
  const before = createInitialGameState()
  const game = trade(before, 'buy', '10')
  assert.equal(game.cash, 9_158_000)
  assert.deepEqual(game.positions.cosmo, { quantity: 10, averagePrice: 84_200 })
  assert.deepEqual(game.trades[0], {
    id: 'trade-1', month: 1, assetId: 'cosmo', side: 'buy', quantity: 10, price: 84_200, totalAmount: 842_000,
  })
  assert.equal(game.feedback?.kind, 'success')
  assert.match(game.feedback!.message, /매수 완료/)
  assert.equal(getGameSummary(game).totalAssets, 10_000_000)
  assert.equal(getPortfolioHoldings(game)[0].profit, 0)
  assert.equal(before.cash, 10_000_000)
  assert.deepEqual(before.positions, {})
})

test('추가 매수는 가중평균 매입가를 계산하며 표시용 반올림을 저장하지 않는다', () => {
  let game = trade(createInitialGameState(), 'buy', '2')
  game = withPrice(game, 'cosmo', 90_001)
  game = trade(game, 'buy', '1')
  const expected = (84_200 * 2 + 90_001) / 3
  assert.equal(game.positions.cosmo.quantity, 3)
  assert.equal(game.positions.cosmo.averagePrice, expected)
  assert.notEqual(expected, Math.round(expected))
  assert.equal(game.cash, 10_000_000 - 84_200 * 2 - 90_001)
  close(getPortfolioHoldings(game)[0].profit, (90_001 - expected) * 3)
})

test('일부 매도는 평균 매입가를 유지하고 전량 매도는 보유분을 제거한다', () => {
  let game = trade(createInitialGameState(), 'buy', '2')
  game = withPrice(game, 'cosmo', 90_001)
  game = trade(game, 'buy', '1')
  const average = game.positions.cosmo.averagePrice
  const cashBeforeSell = game.cash
  game = trade(game, 'sell', '1')
  assert.equal(game.positions.cosmo.quantity, 2)
  assert.equal(game.positions.cosmo.averagePrice, average)
  assert.equal(game.cash, cashBeforeSell + 90_001)
  assert.equal(game.trades[0].side, 'sell')
  assert.match(game.feedback!.message, /매도 완료/)

  game = trade(game, 'sell', '2')
  assert.equal(game.positions.cosmo?.quantity ?? 0, 0)
  assert.equal(getAvailableQuantity(game, 'cosmo', 'sell'), 0)
  assert.deepEqual(getPortfolioHoldings(game), [])
  assert.equal(getGameSummary(game).holdingsValue, 0)
  assert.equal(getGameSummary(game).cashAllocation, 100)
  assert.equal(game.cash, cashBeforeSell + 90_001 * 3)
})

test('현금을 정확히 모두 쓰는 매수와 전량 매도가 가능하다', () => {
  let game = withPrice(createInitialGameState(), 'cosmo', 100_000)
  game = trade(game, 'buy', '100')
  assert.equal(game.cash, 0)
  assert.equal(getGameSummary(game).cashAllocation, 0)
  assert.equal(getPortfolioHoldings(game)[0].allocation, 100)
  game = trade(game, 'sell', '100')
  assert.equal(game.cash, 10_000_000)
  assert.deepEqual(game.positions, {})
})

test('잔액 부족과 보유 수량 부족은 메시지만 바꾸고 거래를 실행하지 않는다', () => {
  const initial = createInitialGameState()
  const failures = [
    { game: initial, side: 'buy' as const, quantity: '119', message: /잔액이 부족/ },
    { game: initial, side: 'sell' as const, quantity: '1', message: /보유 수량이 부족/ },
    { game: trade(initial, 'buy', '5'), side: 'sell' as const, quantity: '6', message: /보유 수량이 부족/ },
  ]
  for (const entry of failures) {
    const result = trade(entry.game, entry.side, entry.quantity)
    assert.equal(result.feedback?.kind, 'error')
    assert.match(result.feedback!.message, entry.message)
    assert.deepEqual({ ...result, feedback: null }, { ...entry.game, feedback: null })
  }
})

test('0·음수·소수·문자·무한대·안전 범위 밖 수량의 매수와 매도를 차단한다', () => {
  const game = trade(createInitialGameState(), 'buy', '10')
  for (const side of ['buy', 'sell'] as const) {
    for (const value of ['', '0', '-1', '1.5', '1e2', '+1', 'abc', 'NaN', 'Infinity', ' ', ' 1 ', '9'.repeat(400)]) {
      const result = trade(game, side, value)
      assert.equal(result.feedback?.kind, 'error', `${side}: ${value}`)
      assert.deepEqual(result.positions, game.positions)
      assert.deepEqual(result.trades, game.trades)
      assert.equal(result.cash, game.cash)
    }
  }
})

test('선택 종목 없음·알 수 없는 종목·유효하지 않은 가격도 안전하게 실패한다', () => {
  const game = createInitialGameState()
  for (const assetId of [null, 'unknown']) {
    const result = trade(game, 'buy', '1', assetId)
    assert.match(result.feedback!.message, /종목을 먼저 선택/)
    assert.equal(result.cash, game.cash)
  }
  for (const price of [0, -1, NaN, Infinity, 1.2]) {
    const result = trade(withPrice(game, 'cosmo', price), 'buy', '1')
    assert.equal(result.feedback?.kind, 'error')
    assert.equal(result.trades.length, 0)
  }
})

test('손익·수익률·현금 및 종목 비중을 동일한 최신 가격으로 계산한다', () => {
  let game = trade(createInitialGameState(), 'buy', '20')
  game = trade(game, 'buy', '100', 'meteor')
  game = withPrice(game, 'cosmo', 90_000)
  game = withPrice(game, 'meteor', 22_000)
  const holdings = getPortfolioHoldings(game)
  const summary = getGameSummary(game, holdings)
  const cosmo = holdings.find((holding) => holding.assetId === 'cosmo')!
  const meteor = holdings.find((holding) => holding.assetId === 'meteor')!

  assert.equal(game.cash, 5_946_000)
  assert.equal(cosmo.valuation, 1_800_000)
  assert.equal(cosmo.profit, 116_000)
  close(cosmo.returnRate, 5_800 / 84_200 * 100)
  assert.equal(meteor.valuation, 2_200_000)
  assert.equal(meteor.profit, -170_000)
  assert.equal(summary.holdingsValue, 4_000_000)
  assert.equal(summary.totalAssets, 9_946_000)
  assert.equal(summary.holdingsProfit, -54_000)
  close(summary.returnRate, -0.54)
  close(summary.cashAllocation, 5_946_000 / 9_946_000 * 100)
  close(summary.cashAllocation + holdings.reduce((sum, holding) => sum + holding.allocation, 0), 100)
})

test('평균 매입가 0·총자산 0·초기자금 0에서도 NaN과 Infinity를 표시하지 않는다', () => {
  const initial = createInitialGameState()
  for (const averagePrice of [0, NaN, Infinity, -100]) {
    const noBasis = { ...initial, positions: { cosmo: { quantity: 1, averagePrice } } }
    const holding = getPortfolioHoldings(noBasis)[0]
    assert.equal(holding.averagePrice, 0)
    assert.equal(holding.returnRate, 0)
    assert.equal(holding.profit, 0)
    assert.ok(Object.values(getGameSummary(noBasis)).every(Number.isFinite))
  }
  const empty = { ...initial, cash: 0, initialCash: 0 }
  assert.equal(getGameSummary(empty).returnRate, 0)
  assert.equal(getGameSummary(empty).cashAllocation, 0)
  assert.ok(Object.values(getGameSummary(empty)).every(Number.isFinite))
})

test('미리보기와 실제 거래가 같은 금액을 사용하고 체결 내역은 이후 가격 변화에도 고정된다', () => {
  const initial = createInitialGameState()
  const estimate = getTradeEstimate(initial, 'cosmo', 'buy', '3')
  let game = trade(initial, 'buy', '3')
  assert.equal(estimate.estimatedAmount, game.trades[0].totalAmount)
  assert.equal(estimate.cashAfterTrade, game.cash)
  const executedTrade = structuredClone(game.trades[0])
  game = withPrice(game, 'cosmo', 95_000)
  assert.deepEqual(game.trades[0], executedTrade)
  assert.equal(getPortfolioHoldings(game)[0].valuation, 285_000)
})
