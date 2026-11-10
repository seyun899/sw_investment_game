import { assets, gameSummary, portfolioHoldings } from '../../data/mockGameData.ts'
import type { AssetFilter, GameAsset, PricePoint, TradeSide } from '../../data/mockGameData.ts'

export type ChartPeriod = 3 | 6 | 'all'
export type PortfolioTab = 'holdings' | 'history'

// 화면 선택과 주문 미리보기만 관리합니다. 현금·보유분·시장 데이터는 상태에 넣지 않습니다.
export interface GameUiState {
  selectedAssetId: string
  category: AssetFilter
  chartPeriod: ChartPeriod
  tradeSide: TradeSide
  quantityInput: string
  portfolioTab: PortfolioTab
}

export type GameUiAction =
  | { type: 'selectAsset'; assetId: string }
  | { type: 'selectCategory'; category: AssetFilter }
  | { type: 'selectPeriod'; period: ChartPeriod }
  | { type: 'selectTradeSide'; side: TradeSide }
  | { type: 'setQuantity'; value: string }
  | { type: 'selectPortfolioTab'; tab: PortfolioTab }

export const initialGameUiState: GameUiState = {
  selectedAssetId: assets[0].id,
  category: '전체',
  chartPeriod: 'all',
  tradeSide: 'buy',
  quantityInput: '1',
  portfolioTab: 'holdings',
}

export function filterAssets(category: AssetFilter): GameAsset[] {
  return category === '전체' ? assets : assets.filter((asset) => asset.category === category)
}

export function selectPriceHistory(history: PricePoint[], period: ChartPeriod): PricePoint[] {
  return period === 'all' ? history : history.slice(-period)
}

export function getAvailableQuantity(asset: GameAsset, side: TradeSide): number {
  if (side === 'buy') return Math.floor(gameSummary.cash / asset.price)
  return portfolioHoldings.find((holding) => holding.assetId === asset.id)?.quantity ?? 0
}

// 빈 값은 편집 중에만 허용하고, 부호·소수·지수 표기·문자는 거부합니다.
// 아주 긴 숫자를 붙여 넣어도 거래 가능 수량으로 제한하므로 금액이 넘치지 않습니다.
export function normalizeQuantityInput(value: string, maxQuantity: number): string | null {
  if (!/^\d*$/.test(value)) return null
  if (value === '') return ''
  return String(Math.min(Number(value), maxQuantity))
}

export function getTradeEstimate(asset: GameAsset, side: TradeSide, quantityInput: string) {
  const quantity = Number(quantityInput || 0)
  const estimatedAmount = asset.price * quantity

  return {
    quantity,
    availableQuantity: getAvailableQuantity(asset, side),
    estimatedAmount,
    cashAfterTrade: gameSummary.cash + (side === 'buy' ? -estimatedAmount : estimatedAmount),
  }
}

export type TradeEstimate = ReturnType<typeof getTradeEstimate>

export function gameUiReducer(state: GameUiState, action: GameUiAction): GameUiState {
  const currentAsset = assets.find((asset) => asset.id === state.selectedAssetId) ?? assets[0]

  switch (action.type) {
    case 'selectAsset': {
      const asset = assets.find((item) => item.id === action.assetId)
      if (!asset || asset.id === state.selectedAssetId) return state

      return {
        ...state,
        selectedAssetId: asset.id,
        category: state.category === '전체' || state.category === asset.category ? state.category : '전체',
        quantityInput: getAvailableQuantity(asset, state.tradeSide) > 0 ? '1' : '0',
      }
    }
    case 'selectCategory': {
      const filtered = filterAssets(action.category)
      const asset = filtered.find((item) => item.id === state.selectedAssetId) ?? filtered[0]
      if (!asset) return state

      return {
        ...state,
        category: action.category,
        selectedAssetId: asset.id,
        quantityInput: asset.id === state.selectedAssetId
          ? state.quantityInput
          : getAvailableQuantity(asset, state.tradeSide) > 0 ? '1' : '0',
      }
    }
    case 'selectPeriod':
      return { ...state, chartPeriod: action.period }
    case 'selectTradeSide':
      return {
        ...state,
        tradeSide: action.side,
        quantityInput: normalizeQuantityInput(state.quantityInput, getAvailableQuantity(currentAsset, action.side)) ?? '0',
      }
    case 'setQuantity': {
      const value = normalizeQuantityInput(action.value, getAvailableQuantity(currentAsset, state.tradeSide))
      return value === null ? state : { ...state, quantityInput: value }
    }
    case 'selectPortfolioTab':
      return { ...state, portfolioTab: action.tab }
  }
}
