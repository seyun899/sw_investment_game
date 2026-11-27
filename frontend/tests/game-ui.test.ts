import assert from 'node:assert/strict'
import { test } from 'node:test'
import { assetCategories, assetDetails, assets as catalog } from '../src/data/mockGameData.ts'
import { createMockMarketUpdate } from '../src/services/mockMarket.ts'
import { getAvailableQuantity, getGameSummary } from '../src/utils/gameCalculations.ts'
import { getTradeEstimate } from '../src/utils/gameTransactions.ts'
import { createGameMainState, gameMainReducer } from '../src/pages/Game-main/gameMainState.ts'
import { filterAssets, selectPriceHistory } from '../src/pages/Game-main/gameUi.ts'

test('종목 변경 시 상세·차트·거래 대상이 동기화되고 수량만 초기화된다', () => {
  let state = createGameMainState()
  state = gameMainReducer(state, { type: 'setQuantity', value: '78' })
  state = gameMainReducer(state, { type: 'selectAsset', assetId: 'solar' })
  const asset = state.game.assets.find((item) => item.id === state.ui.selectedAssetId)!
  const estimate = getTradeEstimate(state.game, state.ui.selectedAssetId, state.ui.tradeSide, state.ui.quantityInput)
  assert.equal(asset.name, '솔라 플레이 파워')
  assert.ok(assetDetails[asset.id].description)
  assert.equal(state.ui.quantityInput, '1')
  assert.equal(estimate.estimatedAmount, 41_300)
  assert.equal(estimate.availableQuantity, 242)
  assert.equal(state.game.histories[asset.id].at(-1)?.price, asset.price)
  assert.equal(state.game.cash, 10_000_000)
})

test('모든 카테고리를 순회해도 선택 종목이 필터 결과에 남고 전체 복귀 시 선택을 유지한다', () => {
  let state = createGameMainState()
  for (const category of assetCategories) {
    state = gameMainReducer(state, { type: 'selectCategory', category })
    const visible = filterAssets(state.ui.category, state.game.assets)
    assert.ok(visible.some((asset) => asset.id === state.ui.selectedAssetId))
    assert.ok(visible.every((asset) => category === '전체' || asset.category === category))
  }
  const selected = state.ui.selectedAssetId
  state = gameMainReducer(state, { type: 'selectCategory', category: '전체' })
  assert.equal(state.ui.selectedAssetId, selected)
  assert.equal(filterAssets(state.ui.category, state.game.assets).length, catalog.length)
})

test('같은 카테고리의 선택은 유지하고 숨겨지는 선택은 첫 종목으로 변경한다', () => {
  let state = gameMainReducer(createGameMainState(), { type: 'selectAsset', assetId: 'solar' })
  state = gameMainReducer(state, { type: 'selectCategory', category: '에너지' })
  assert.equal(state.ui.selectedAssetId, 'solar')
  state = gameMainReducer(state, { type: 'selectCategory', category: '바이오' })
  assert.equal(state.ui.selectedAssetId, 'nebula')
  state = gameMainReducer(state, { type: 'selectAsset', assetId: 'meteor' })
  assert.equal(state.ui.category, '전체')
  assert.equal(state.ui.selectedAssetId, 'meteor')
  state = gameMainReducer(state, { type: 'selectAsset', assetId: 'unknown' })
  assert.equal(state.ui.selectedAssetId, 'meteor')
})

test('기간 선택은 기록된 최근 3개·6개·전체 이력만 반환하고 빈 과거를 만들지 않는다', () => {
  let state = createGameMainState()
  for (const period of [3, 6, 'all'] as const) {
    assert.equal(selectPriceHistory(state.game.histories.cosmo, period).length, 1)
  }
  for (let month = 2; month <= 7; month++) {
    state = gameMainReducer(state, { type: 'advanceMonth', update: createMockMarketUpdate(state.game)! })
  }
  state = gameMainReducer(state, { type: 'selectPeriod', period: 3 })
  assert.deepEqual(selectPriceHistory(state.game.histories.cosmo, state.ui.chartPeriod).map((point) => point.month), [5, 6, 7])
  state = gameMainReducer(state, { type: 'selectPeriod', period: 6 })
  assert.deepEqual(selectPriceHistory(state.game.histories.cosmo, state.ui.chartPeriod).map((point) => point.month), [2, 3, 4, 5, 6, 7])
  state = gameMainReducer(state, { type: 'selectPeriod', period: 'all' })
  assert.equal(selectPriceHistory(state.game.histories.cosmo, state.ui.chartPeriod).length, 7)
})

test('음수·소수·문자·과도한 수량은 입력 오류를 표시하고 기존 유효 수량으로도 체결하지 않는다', () => {
  const initial = createGameMainState()
  for (const value of ['-1', '1.5', '+1', '1e3', 'abc', 'NaN', 'Infinity', ' ', '１２', '9'.repeat(400)]) {
    let state = gameMainReducer(initial, { type: 'setQuantity', value })
    assert.equal(state.ui.quantityInput, '1')
    assert.ok(state.ui.quantityError)
    state = gameMainReducer(state, { type: 'executeTrade' })
    assert.equal(state.game.feedback?.kind, 'error')
    assert.equal(state.game.cash, 10_000_000)
    assert.deepEqual(state.game.trades, [])
  }
})

test('빈 입력·0은 편집할 수 있으나 거래는 실패하며, 유효 입력 후 오류가 사라진다', () => {
  let state = createGameMainState()
  for (const value of ['', '0']) {
    state = gameMainReducer(state, { type: 'setQuantity', value })
    state = gameMainReducer(state, { type: 'executeTrade' })
    assert.equal(state.game.feedback?.kind, 'error')
  }
  state = gameMainReducer(state, { type: 'setQuantity', value: '00012' })
  assert.equal(state.ui.quantityInput, '12')
  assert.equal(state.ui.quantityError, null)
  assert.equal(state.game.feedback, null)
  state = gameMainReducer(state, { type: 'executeTrade' })
  assert.equal(state.game.positions.cosmo.quantity, 12)
  assert.equal(state.game.feedback?.kind, 'success')
})

test('잔액 초과 입력은 보정하지 않고 미리보기와 체결 시 모두 부족 사유를 안내한다', () => {
  let state = gameMainReducer(createGameMainState(), { type: 'setQuantity', value: '119' })
  assert.equal(state.ui.quantityInput, '119')
  const estimate = getTradeEstimate(state.game, 'cosmo', 'buy', state.ui.quantityInput)
  assert.match(estimate.error!, /잔액이 부족/)
  assert.equal(estimate.cashAfterTrade, null)
  state = gameMainReducer(state, { type: 'executeTrade' })
  assert.equal(state.game.feedback?.kind, 'error')
  assert.equal(state.game.trades.length, 0)
})

test('매수·매도 탭과 거래 가능 수량은 실제 보유분과 현금을 따른다', () => {
  let state = createGameMainState()
  state = gameMainReducer(state, { type: 'setQuantity', value: '10' })
  state = gameMainReducer(state, { type: 'executeTrade' })
  state = gameMainReducer(state, { type: 'selectTradeSide', side: 'sell' })
  assert.equal(state.ui.tradeSide, 'sell')
  assert.equal(getAvailableQuantity(state.game, 'cosmo', 'sell'), 10)
  state = gameMainReducer(state, { type: 'executeTrade' })
  assert.equal(state.game.cash, 10_000_000)
  assert.equal(getAvailableQuantity(state.game, 'cosmo', 'sell'), 0)
  assert.match(state.game.feedback!.message, /매도 완료/)
})

test('증감·비율·최대 수량으로 설정한 주문의 예상 금액이 정확하다', () => {
  const initial = createGameMainState()
  const available = getAvailableQuantity(initial.game, 'cosmo', 'buy')
  for (const quantity of [0, 1, 2, Math.floor(available * 0.25), Math.floor(available * 0.5), available]) {
    const state = gameMainReducer(initial, { type: 'setQuantity', value: String(quantity) })
    const estimate = getTradeEstimate(state.game, 'cosmo', 'buy', state.ui.quantityInput)
    assert.equal(estimate.quantity, quantity)
    assert.equal(estimate.estimatedAmount, quantity * 84_200)
  }
})

test('빠른 연속 매수도 최신 잔액으로 검증하므로 현금을 중복 사용하지 않는다', () => {
  let state = gameMainReducer(createGameMainState(), { type: 'setQuantity', value: '118' })
  state = gameMainReducer(state, { type: 'executeTrade' })
  state = gameMainReducer(state, { type: 'executeTrade' })
  assert.equal(state.game.trades.length, 1)
  assert.equal(state.game.cash, 64_400)
  assert.equal(state.game.positions.cosmo.quantity, 118)
  assert.equal(state.game.feedback?.kind, 'error')
})

test('차트 기간·카테고리·포트폴리오 탭 선택은 월 진행과 거래 후에도 유지된다', () => {
  let state = createGameMainState()
  state = gameMainReducer(state, { type: 'selectPeriod', period: 3 })
  state = gameMainReducer(state, { type: 'selectCategory', category: '에너지' })
  state = gameMainReducer(state, { type: 'selectPortfolioTab', tab: 'history' })
  state = gameMainReducer(state, { type: 'executeTrade' })
  state = gameMainReducer(state, { type: 'advanceMonth', update: createMockMarketUpdate(state.game)! })
  assert.equal(state.ui.chartPeriod, 3)
  assert.equal(state.ui.category, '에너지')
  assert.equal(state.ui.portfolioTab, 'history')
  assert.equal(state.game.trades.length, 1)
  state = gameMainReducer(state, { type: 'selectPortfolioTab', tab: 'holdings' })
  assert.equal(state.ui.portfolioTab, 'holdings')
})

test('종목 미선택 상태의 거래도 실패 메시지를 표시한다', () => {
  const initial = createGameMainState()
  const state = gameMainReducer({ ...initial, ui: { ...initial.ui, selectedAssetId: null } }, { type: 'executeTrade' })
  assert.equal(state.game.feedback?.kind, 'error')
  assert.match(state.game.feedback!.message, /종목을 먼저 선택/)
  assert.equal(state.game.cash, 10_000_000)
})

test('선택·미리보기·거래·월 진행은 초기 Mock 카탈로그를 변경하지 않는다', () => {
  const before = structuredClone(catalog)
  let state = createGameMainState()
  for (const asset of state.game.assets) {
    state = gameMainReducer(state, { type: 'selectAsset', assetId: asset.id })
    getTradeEstimate(state.game, asset.id, 'buy', '1')
  }
  state = gameMainReducer(state, { type: 'executeTrade' })
  state = gameMainReducer(state, { type: 'advanceMonth', update: createMockMarketUpdate(state.game)! })
  assert.deepEqual(catalog, before)
  const summary = getGameSummary(state.game)
  assert.equal(summary.totalAssets, summary.cash + summary.holdingsValue)
})
