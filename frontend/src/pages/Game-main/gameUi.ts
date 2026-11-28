import { assets as initialAssets } from '../../data/mockGameData.ts'
import type { AssetFilter, GameAsset, PricePoint, TradeSide } from '../../types/game.ts'
import { QUANTITY_ERROR } from '../../utils/gameTransactions.ts'

export type ChartPeriod = 3 | 6 | 'all'
export type PortfolioTab = 'holdings' | 'history'
export type GameSection = '주식' | '뉴스' | '이벤트' | '랭킹' | '업적' | '특수 이벤트'
export type NewsView = 'feed' | 'connections'
export type ChainSelection = { kind: 'news' | 'event'; id: string }

// 화면 선택만 관리합니다. 거래·시장 상태는 별도 GameState가 소유합니다.
export interface GameUiState {
  section: GameSection
  newsView: NewsView
  newsSelection: ChainSelection | null
  selectedAssetId: string | null
  category: AssetFilter
  chartPeriod: ChartPeriod
  tradeSide: TradeSide
  quantityInput: string
  quantityError: string | null
  portfolioTab: PortfolioTab
}

export type GameUiAction =
  | { type: 'selectSection'; section: GameSection }
  | { type: 'selectNewsView'; view: NewsView }
  | { type: 'openNewsConnections'; selection: ChainSelection | null }
  | { type: 'selectAsset'; assetId: string }
  | { type: 'selectCategory'; category: AssetFilter }
  | { type: 'selectPeriod'; period: ChartPeriod }
  | { type: 'selectTradeSide'; side: TradeSide }
  | { type: 'setQuantity'; value: string }
  | { type: 'selectPortfolioTab'; tab: PortfolioTab }

export const initialGameUiState: GameUiState = {
  section: '주식',
  newsView: 'feed',
  newsSelection: null,
  selectedAssetId: initialAssets[0]?.id ?? null,
  category: '전체',
  chartPeriod: 'all',
  tradeSide: 'buy',
  quantityInput: '1',
  quantityError: null,
  portfolioTab: 'holdings',
}

export function filterAssets(category: AssetFilter, assets: GameAsset[]): GameAsset[] {
  return category === '전체' ? assets : assets.filter((asset) => asset.category === category)
}

export function selectPriceHistory(history: PricePoint[], period: ChartPeriod): PricePoint[] {
  return period === 'all' ? history : history.slice(-period)
}

// 빈 값과 0은 편집 중에 허용합니다. 실행 시 양의 정수를 다시 검증합니다.
// 잔액·보유분 초과는 자동 보정하지 않고 거래 차단 사유로 안내합니다.
export function normalizeQuantityInput(value: string): string | null {
  if (!/^\d*$/.test(value)) return null
  if (value === '') return ''
  return Number.isSafeInteger(Number(value)) ? String(Number(value)) : null
}

export function gameUiReducer(state: GameUiState, action: GameUiAction, assets: GameAsset[]): GameUiState {
  switch (action.type) {
    case 'selectSection':
      return { ...state, section: action.section }
    case 'selectNewsView':
      return { ...state, section: '뉴스', newsView: action.view }
    case 'openNewsConnections':
      return { ...state, section: '뉴스', newsView: 'connections', newsSelection: action.selection }
    case 'selectAsset': {
      const asset = assets.find((item) => item.id === action.assetId)
      if (!asset || asset.id === state.selectedAssetId) return state

      return {
        ...state,
        selectedAssetId: asset.id,
        category: state.category === '전체' || state.category === asset.category ? state.category : '전체',
        quantityInput: '1',
        quantityError: null,
      }
    }
    case 'selectCategory': {
      const filtered = filterAssets(action.category, assets)
      const asset = filtered.find((item) => item.id === state.selectedAssetId) ?? filtered[0]
      if (!asset) return state

      return {
        ...state,
        category: action.category,
        selectedAssetId: asset.id,
        quantityInput: asset.id === state.selectedAssetId
          ? state.quantityInput
          : '1',
        quantityError: asset.id === state.selectedAssetId ? state.quantityError : null,
      }
    }
    case 'selectPeriod':
      return { ...state, chartPeriod: action.period }
    case 'selectTradeSide':
      return {
        ...state,
        tradeSide: action.side,
        quantityError: null,
      }
    case 'setQuantity': {
      const value = normalizeQuantityInput(action.value)
      return value === null
        ? { ...state, quantityError: QUANTITY_ERROR }
        : { ...state, quantityInput: value, quantityError: null }
    }
    case 'selectPortfolioTab':
      return { ...state, portfolioTab: action.tab }
  }
}
