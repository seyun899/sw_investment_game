export type AssetCategory =
  | '에너지' | '바이오' | '자원' | '외계 교류' | '여행' | '건설' | '방산' | '엔터' | '기술' | 'ETF'
export type AssetFilter = string
export type TradeSide = 'buy' | 'sell'

export type AugmentEffectType = 'CATEGORY_RATE_BONUS' | 'CASH_BONUS' | 'ALL_RATE_BONUS' | 'NORMAL_EVENT'

export interface NormalEventDefinition {
  id: NewsEventId
  grade: 1 | 2 | 3
  title: string
  description: string
  effects: Array<{ category: string; rate: number }>
  questEvent?: boolean
  cashDelta?: number
}

export interface AugmentOption {
  id: string
  title: string
  description: string
  effectType: AugmentEffectType
  targetCategory: string | null
  value: number
  durationMonths: number
  normalEvent?: NormalEventDefinition | null
}

export interface ActiveAugment {
  id: string
  title: string
  description: string
  effectType: AugmentEffectType
  targetCategory: string | null
  value: number
  remainingMonths: number
  normalEvent?: NormalEventDefinition | null
}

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
  | 'q01' | 'q02' | 'q03' | 'q04' | 'q05' | 'q06'

export interface NewsEvent {
  id: NewsEventId
  grade: 1 | 2 | 3
  title: string
  description: string
  image: string
  effects: Array<{ category: AssetCategory; rate: number }>
  questEvent?: boolean
  cashDelta?: number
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

export interface TriggerNews {
  id: string
  title: string | null
  description: string | null
  discoveredMonth: number | null
}

export interface SpecialOccurrence {
  eventId: string
  month: number
  newsIds: string[]
  effects: Array<{ category: string; rate: number }>
  cashDelta: number
  extraMonthsSkipped: number
  priceChanges: Array<{ assetId: string; before: number; after: number }>
}

export interface SpecialChain {
  id: string
  requiredNewsIds: string[]
  discoveredCount: number
  title: string | null
  description: string | null
  occurrence: SpecialOccurrence | null
}

export interface EventChainState {
  news: TriggerNews[]
  chains: SpecialChain[]
  surpriseHistory: Array<{
    eventId: string; month: number; title: string; description: string
    targetCategory: string | null; rateDelta: number; cashDelta: number
  }>
  lastTransition: { fromMonth: number; toMonth: number; extraMonthsSkipped: number } | null
}

export interface GameState {
  quests?: { questId: number; name: string; description: string; completed: boolean }[]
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
  pendingAugments: AugmentOption[]
  activeAugments: ActiveAugment[]
  newsTriggerCount: number
  eventChain: EventChainState
  canTrade?: boolean
  pendingSettlement?: MonthlySettlementReport | null
}

export interface MonthlySettlementReport {
  id: string
  fromMonth: number
  toMonth: number
  partial: boolean
  previousCash: number
  cash: number
  previousHoldingsValue: number
  holdingsValue: number
  previousTotalAssets: number
  totalAssets: number
  totalChange: number
  changeRate: number
  stockProfit: number
  realizedProfit: number
  unrealizedChange: number
  dantaProfit: number
  cashChange: number
  positions: {
    assetId: string; name: string; category: string
    previousQuantity: number; quantity: number
    previousPrice: number; price: number
    previousValue: number; value: number; valueChange: number
  }[]
  dantaResults: { assetId: string; name: string; initialCash: number; returnedCash: number; profit: number }[]
  cashEntries: { title: string; amount: number }[]
}

export interface DantaSession {
  assetId: string
  initialCash: number
  cash: number
  unitQuantity: number
  shares: number
}

export interface MarketUpdate {
  month: number
  prices: Record<string, number>
  event: MarketEvent
}

export type GameAction =
  | { type: 'executeTrade'; assetId: string | null; side: TradeSide; quantityInput: string }
  | { type: 'selectEvent'; eventId: NewsEventId }
  | { type: 'advanceMonth'; update: MarketUpdate }
