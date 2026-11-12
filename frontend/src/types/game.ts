export type AssetCategory =
  | '에너지' | '바이오' | '자원' | '외계 교류' | '여행' | '건설' | '방산' | '엔터' | '기술' | 'ETF'
export type AssetFilter = '전체' | AssetCategory
export type TradeSide = 'buy' | 'sell'

export interface GameAsset {
  id: string
  name: string
  symbol: string
  category: AssetCategory
  price: number
  changeRate: number
  trend: number[]
}

export interface PricePoint {
  month: number
  price: number
}

export interface AssetDetailData {
  description: string
  chartEvent?: { month: number; label: string }
}

export interface Position {
  quantity: number
  // 계산 시 반올림하지 않습니다. 일부 매도 후에도 이 값을 그대로 유지합니다.
  averagePrice: number
}

export interface PortfolioHolding extends Position {
  assetId: string
  valuation: number
  profit: number
  returnRate: number
  allocation: number
}

export interface GameTrade {
  id: string
  month: number
  assetId: string
  side: TradeSide
  quantity: number
  price: number
  totalAmount: number
}

export interface GameSummary {
  currentMonth: number
  totalMonths: number
  initialCash: number
  cash: number
  holdingsValue: number
  totalAssets: number
  returnRate: number
  holdingsProfit: number
  cashAllocation: number
}

export interface MarketEvent {
  title: string
  description: string
  countdown: string
}

export interface MarketOverviewData {
  index: number
  changeRate: number
  sentiment: string
  gainers: string[]
  losers: string[]
}

export interface TradeFeedback {
  kind: 'success' | 'error'
  message: string
}

export interface GameState {
  currentMonth: number
  totalMonths: number
  initialCash: number
  cash: number
  assets: GameAsset[]
  positions: Record<string, Position>
  histories: Record<string, PricePoint[]>
  trades: GameTrade[]
  marketEvent: MarketEvent
  feedback: TradeFeedback | null
}

// 시연용 생성기와 실제 API 어댑터가 같은 형태의 월별 가격 스냅샷을 반환합니다.
export interface MarketUpdate {
  month: number
  prices: Record<string, number>
  event: MarketEvent
}

export type GameAction =
  | { type: 'executeTrade'; assetId: string | null; side: TradeSide; quantityInput: string }
  | { type: 'advanceMonth'; update: MarketUpdate }
