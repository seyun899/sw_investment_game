export type AssetCategory =
  | '에너지' | '바이오' | '자원' | '외계 교류' | '여행' | '건설' | '방산' | '엔터' | '기술' | 'ETF'
export type AssetFilter = string
export type TradeSide = 'buy' | 'sell'

export interface GameAsset {
  id: string
  name: string
  symbol: string
  category: string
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
  eventId?: NewsEventId
  title: string
  description: string
  countdown: string
}

export type NewsEventId =
  | 'alien-visit' | 'general-ai' | 'alien-virus' | 'solar-storm' | 'new-continent'
  | 'city-renewal' | 'lunar-mine' | 'thermal-metal' | 'recycling-microbe' | 'fusion-power' | 'rare-earth-ban'
  | 'aurora-tourism' | 'platform-outage' | 'alien-cure'
  | 'energy-curfew' | 'asteroid-strike' | 'currency-adoption' | 'modular-habitat' | 'defense-drill' | 'quantum-communication'
  | 'zero-g-sports-league' | 'asteroid-deflection-test'
  | 'alien-invasion-declaration'

export interface NewsEvent {
  id: NewsEventId
  grade: 1 | 2 | 3
  title: string
  description: string
  image: string
  effects: Array<{ category: AssetCategory; rate: number }>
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
  status?: 'PLAYING' | 'FINISHED'
  portfolio?: Omit<GameSummary, 'currentMonth' | 'totalMonths' | 'initialCash'> & { holdings: PortfolioHolding[] }
  currentMonth: number
  totalMonths: number
  initialCash: number
  cash: number
  assets: GameAsset[]
  positions: Record<string, Position>
  histories: Record<string, PricePoint[]>
  trades: GameTrade[]
  marketEvent: MarketEvent
  pendingEventId: NewsEventId | null
  discoveredEvents: Partial<Record<NewsEventId, number>>
  feedback: TradeFeedback | null
  dantaUsesMonth?: number
  dantaSession?: DantaSession | null
}

export interface DantaSession {
  assetId: string
  initialCash: number
  cash: number
  unitQuantity: number
  shares: number
}

// 시연용 생성기와 실제 API 어댑터가 같은 형태의 월별 가격 스냅샷을 반환합니다.
export interface MarketUpdate {
  month: number
  prices: Record<string, number>
  event: MarketEvent
}

export type GameAction =
  | { type: 'executeTrade'; assetId: string | null; side: TradeSide; quantityInput: string }
  | { type: 'selectEvent'; eventId: NewsEventId }
  | { type: 'advanceMonth'; update: MarketUpdate }
