import assert from 'node:assert/strict'
import { test } from 'node:test'
import {
  assetCategories, assetDetails, assets, gameSummary, mockTrades, portfolioHoldings,
} from '../src/data/mockGameData.ts'
import {
  filterAssets, gameUiReducer, getAvailableQuantity, getTradeEstimate,
  initialGameUiState, selectPriceHistory,
} from '../src/pages/Game-main/gameUi.ts'

const cosmo = assets.find((asset) => asset.id === 'cosmo')!
const solar = assets.find((asset) => asset.id === 'solar')!

test('종목 변경 시 거래 단가·가능 수량·차트가 같은 종목을 참조하고 수량은 초기화된다', () => {
  const before = { ...initialGameUiState, quantityInput: '78' }
  const state = gameUiReducer(before, { type: 'selectAsset', assetId: 'solar' })
  const asset = assets.find((item) => item.id === state.selectedAssetId)!
  const estimate = getTradeEstimate(asset, state.tradeSide, state.quantityInput)

  assert.equal(state.quantityInput, '1')
  assert.equal(estimate.estimatedAmount, 41_300)
  assert.equal(estimate.availableQuantity, 160)
  assert.equal(estimate.cashAfterTrade, 6_588_700)
  assert.equal(assetDetails[asset.id].history.at(-1)?.price, asset.price)
  assert.equal(before.selectedAssetId, 'cosmo')
  assert.equal(before.quantityInput, '78')
})

test('모든 카테고리를 순회해도 선택 종목은 표시 목록에 포함된다', () => {
  let state = initialGameUiState

  for (const category of assetCategories) {
    state = gameUiReducer(state, { type: 'selectCategory', category })
    const visible = filterAssets(state.category)
    assert.ok(visible.length > 0)
    assert.ok(visible.some((asset) => asset.id === state.selectedAssetId))
    assert.ok(visible.every((asset) => category === '전체' || asset.category === category))
  }

  const selectedId = state.selectedAssetId
  state = gameUiReducer(state, { type: 'selectCategory', category: '전체' })
  assert.equal(state.selectedAssetId, selectedId)
  assert.equal(filterAssets(state.category).length, 20)
})

test('카테고리 안의 선택은 유지하고, 숨겨지는 선택은 해당 카테고리의 첫 종목으로 바꾼다', () => {
  let state = gameUiReducer(initialGameUiState, { type: 'selectAsset', assetId: 'solar' })
  state = gameUiReducer(state, { type: 'selectCategory', category: '에너지' })
  assert.equal(state.selectedAssetId, 'solar')

  state = gameUiReducer(state, { type: 'selectCategory', category: '바이오' })
  assert.equal(state.selectedAssetId, 'nebula')
  assert.equal(state.quantityInput, '1')
})

test('필터 밖 종목 선택과 존재하지 않는 ID도 선택 상태를 깨뜨리지 않는다', () => {
  let state = gameUiReducer(initialGameUiState, { type: 'selectCategory', category: '바이오' })
  state = gameUiReducer(state, { type: 'selectAsset', assetId: 'meteor' })
  assert.equal(state.category, '전체')
  assert.equal(state.selectedAssetId, 'meteor')
  assert.equal(gameUiReducer(state, { type: 'selectAsset', assetId: 'unknown' }), state)
})

test('3개월·6개월·전체 기간은 최근 3개·6개·전체 월별 데이터를 표시한다', () => {
  const history = assetDetails.cosmo.history
  let state = gameUiReducer(initialGameUiState, { type: 'selectPeriod', period: 3 })
  assert.deepEqual(selectPriceHistory(history, state.chartPeriod).map((point) => point.month), [4, 5, 6])
  state = gameUiReducer(state, { type: 'selectPeriod', period: 6 })
  assert.deepEqual(selectPriceHistory(history, state.chartPeriod).map((point) => point.month), [1, 2, 3, 4, 5, 6])
  state = gameUiReducer(state, { type: 'selectPeriod', period: 'all' })
  assert.equal(selectPriceHistory(history, state.chartPeriod).length, 7)
  assert.equal(history.length, 7)
})

test('모든 종목의 기간별 가격 이력은 현재가로 끝나고, 보유분은 선택 종목에만 대응한다', () => {
  for (const asset of assets) {
    for (const period of [3, 6, 'all'] as const) {
      const history = selectPriceHistory(assetDetails[asset.id].history, period)
      assert.equal(history.at(-1)?.price, asset.price)
      assert.ok(history.every((point) => Number.isFinite(point.price) && point.price > 0))
      assert.ok(history.every((point, index) => index === 0 || point.month > history[index - 1].month))
    }
  }
  assert.equal(getAvailableQuantity(cosmo, 'sell'), 20)
  assert.equal(getAvailableQuantity(solar, 'sell'), 0)
})

test('매수에서 매도로 전환하면 보유 수량으로 제한하고 예상 현금은 매도 금액만큼 증가한다', () => {
  let state = gameUiReducer(initialGameUiState, { type: 'setQuantity', value: '78' })
  state = gameUiReducer(state, { type: 'selectTradeSide', side: 'sell' })
  assert.equal(state.quantityInput, '20')
  const estimate = getTradeEstimate(cosmo, state.tradeSide, state.quantityInput)
  assert.equal(estimate.estimatedAmount, 1_684_000)
  assert.equal(estimate.cashAfterTrade, 8_314_000)
  assert.equal(portfolioHoldings[0].quantity, 20)
})

test('보유하지 않은 종목의 매도 수량과 금액은 0이며 수량을 늘릴 수 없다', () => {
  let state = gameUiReducer(initialGameUiState, { type: 'selectTradeSide', side: 'sell' })
  state = gameUiReducer(state, { type: 'selectAsset', assetId: 'solar' })
  state = gameUiReducer(state, { type: 'setQuantity', value: '100' })
  assert.equal(state.quantityInput, '0')
  assert.deepEqual(getTradeEstimate(solar, state.tradeSide, state.quantityInput), {
    quantity: 0, availableQuantity: 0, estimatedAmount: 0, cashAfterTrade: gameSummary.cash,
  })
})

test('음수·소수·지수 표기·문자·공백 입력은 기존의 유효한 수량을 유지한다', () => {
  const state = gameUiReducer(initialGameUiState, { type: 'setQuantity', value: '12' })
  for (const value of ['-1', '1.5', '1e3', '+2', 'abc', 'NaN', 'Infinity', ' ', ' 2 ', '0x10', '１２']) {
    assert.equal(gameUiReducer(state, { type: 'setQuantity', value }), state, value)
  }
})

test('입력을 비웠다가 다시 작성할 수 있고, 앞자리 0과 아주 큰 입력은 정규화된다', () => {
  let state = gameUiReducer(initialGameUiState, { type: 'setQuantity', value: '' })
  assert.equal(state.quantityInput, '')
  assert.equal(getTradeEstimate(cosmo, state.tradeSide, state.quantityInput).estimatedAmount, 0)
  state = gameUiReducer(state, { type: 'setQuantity', value: '00012' })
  assert.equal(state.quantityInput, '12')
  state = gameUiReducer(state, { type: 'setQuantity', value: '9'.repeat(400) })
  assert.equal(state.quantityInput, '78')
  assert.ok(Number.isSafeInteger(getTradeEstimate(cosmo, state.tradeSide, state.quantityInput).estimatedAmount))
})

test('수량 0·증감·25%·50%·최대 수량에 따른 예상 금액이 일치한다', () => {
  for (const quantity of [0, 1, 2, 19, 39, 78]) {
    const state = gameUiReducer(initialGameUiState, { type: 'setQuantity', value: String(quantity) })
    const estimate = getTradeEstimate(cosmo, state.tradeSide, state.quantityInput)
    assert.equal(estimate.quantity, quantity)
    assert.equal(estimate.estimatedAmount, 84_200 * quantity)
    assert.equal(estimate.cashAfterTrade, 6_630_000 - 84_200 * quantity)
  }
})

test('차트 기간과 거래 내역 탭 선택은 다른 화면 선택을 변경하지 않는다', () => {
  let state = gameUiReducer(initialGameUiState, { type: 'selectPeriod', period: 3 })
  state = gameUiReducer(state, { type: 'selectPortfolioTab', tab: 'history' })
  state = gameUiReducer(state, { type: 'selectAsset', assetId: 'solar' })
  assert.equal(state.chartPeriod, 3)
  assert.equal(state.portfolioTab, 'history')
  state = gameUiReducer(state, { type: 'selectPortfolioTab', tab: 'holdings' })
  assert.equal(state.portfolioTab, 'holdings')
  assert.equal(state.selectedAssetId, 'solar')
})

test('UI 선택과 미리보기는 실제 현금·보유분·현재가·거래 내역을 변경하지 않는다', () => {
  const before = structuredClone({ gameSummary, assets, assetDetails, portfolioHoldings, mockTrades })
  let state = initialGameUiState

  for (const asset of assets) {
    state = gameUiReducer(state, { type: 'selectAsset', assetId: asset.id })
    for (const side of ['buy', 'sell'] as const) {
      state = gameUiReducer(state, { type: 'selectTradeSide', side })
      state = gameUiReducer(state, { type: 'setQuantity', value: '99999' })
      getTradeEstimate(asset, side, state.quantityInput)
    }
  }

  assert.deepEqual({ gameSummary, assets, assetDetails, portfolioHoldings, mockTrades }, before)
  assert.equal(gameSummary.cash + gameSummary.holdingsValue, gameSummary.totalAssets)
  assert.equal(gameSummary.currentMonth, 6)
})
