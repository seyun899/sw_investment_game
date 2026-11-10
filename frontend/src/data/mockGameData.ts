export type AssetCategory =
  | '에너지' | '바이오' | '자원' | '외계 교류' | '여행' | '건설' | '보험' | '기술' | 'ETF'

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
  high: number
  low: number
  quantity: number
  profit: number
  history: PricePoint[]
  chartEvent: { month: number; label: string }
}

export interface PortfolioHolding {
  assetId: string
  quantity: number
  averagePrice: number
  valuation: number
  profit: number
  returnRate: number
  allocation: number
}

// 화면 검토용 고정 데이터. 게임 상태나 거래 처리는 포함하지 않습니다.
export const gameSummary = {
  currentMonth: 6,
  totalMonths: 12,
  initialCash: 10_000_000,
  cash: 6_630_000,
  holdingsValue: 4_054_000,
  totalAssets: 10_684_000,
  returnRate: 6.84,
  holdingsProfit: 684_000,
  cashAllocation: 62.06,
}

export const assetCategories: Array<'전체' | AssetCategory> = [
  '전체', '에너지', '바이오', '자원', '외계 교류', '여행', '건설', '보험', '기술', 'ETF',
]

export const assets: GameAsset[] = [
  { id: 'cosmo', name: '코스모 에너지', symbol: 'CSME', category: '에너지', price: 84_200, changeRate: -2.1, trend: [18, 22, 21, 13, 14, 5, 9, 10, 20, 21, 18, 10] },
  { id: 'solar', name: '솔라 플레이 파워', symbol: 'SLPW', category: '에너지', price: 41_300, changeRate: 4.6, trend: [23, 15, 13, 7, 12, 6, 5, 12, 12, 15, 13, 20] },
  { id: 'fusion', name: '핵융합 공사', symbol: 'FUSN', category: '에너지', price: 128_500, changeRate: -0.3, trend: [11, 12, 7, 8, 15, 20, 20, 19, 24, 28, 28, 27] },
  { id: 'nebula', name: '네뷸라 바이오', symbol: 'NEBA', category: '바이오', price: 156_000, changeRate: -4.1, trend: [27, 24, 20, 15, 16, 13, 12, 8, 7, 9, 13, 9] },
  { id: 'geno', name: '제노 메디컬', symbol: 'GNMD', category: '바이오', price: 72_400, changeRate: -0.7, trend: [24, 18, 19, 23, 21, 20, 16, 11, 9, 13, 6, 5] },
  { id: 'meteor', name: '운석 광업', symbol: 'MTRM', category: '자원', price: 23_700, changeRate: -4.4, trend: [13, 8, 8, 18, 26, 18, 26, 15, 15, 22, 26, 18] },
  { id: 'asteroid', name: '아스테로이드 메탈', symbol: 'ASTM', category: '자원', price: 58_900, changeRate: 1.6, trend: [5, 10, 14, 16, 18, 20, 16, 20, 24, 23, 24, 26] },
  { id: 'crystal', name: '크리스탈 채굴', symbol: 'CRYM', category: '자원', price: 34_600, changeRate: -0.3, trend: [8, 6, 7, 3, 9, 8, 15, 13, 20, 25, 24, 24] },
  { id: 'orora', name: '오로라 관광', symbol: 'AURA', category: '여행', price: 67_800, changeRate: 6.1, trend: [4, 6, 9, 8, 14, 11, 16, 20, 19, 24, 23, 28] },
  { id: 'orbital', name: '오비탈 항우정', symbol: 'ORBT', category: '여행', price: 93_200, changeRate: -3.7, trend: [26, 23, 25, 19, 21, 16, 17, 10, 14, 8, 10, 5] },
  { id: 'stardust', name: '스타더스트 여행', symbol: 'SDST', category: '여행', price: 45_600, changeRate: 1.2, trend: [8, 10, 9, 15, 12, 19, 15, 20, 18, 23, 21, 25] },
  { id: 'alien', name: '안드로메다 교역', symbol: 'ANDT', category: '외계 교류', price: 112_300, changeRate: 1.8, trend: [6, 9, 8, 14, 11, 17, 15, 20, 18, 22, 20, 26] },
  { id: 'first-contact', name: '퍼스트 콘택트', symbol: 'FSTC', category: '외계 교류', price: 76_500, changeRate: -1.2, trend: [26, 21, 23, 18, 20, 14, 17, 11, 13, 7, 10, 6] },
  { id: 'nova', name: '노바 건설', symbol: 'NOVA', category: '건설', price: 38_200, changeRate: 2.0, trend: [4, 9, 7, 12, 10, 17, 14, 20, 17, 22, 21, 27] },
  { id: 'lunar', name: '루나 해비타트', symbol: 'LUNA', category: '건설', price: 54_800, changeRate: 0.8, trend: [7, 10, 8, 12, 11, 15, 12, 18, 16, 21, 19, 23] },
  { id: 'starshield', name: '스타실드 보험', symbol: 'SHLD', category: '보험', price: 62_100, changeRate: 2.2, trend: [5, 9, 7, 12, 10, 16, 14, 19, 17, 22, 20, 27] },
  { id: 'quantum', name: '퀀텀 코어', symbol: 'QNTM', category: '기술', price: 184_000, changeRate: 1.9, trend: [5, 8, 7, 12, 10, 17, 14, 20, 18, 25, 23, 29] },
  { id: 'cosmic-ai', name: '코스믹 AI', symbol: 'CSAI', category: '기술', price: 97_600, changeRate: -1.4, trend: [28, 25, 27, 20, 22, 17, 19, 12, 14, 8, 10, 5] },
  { id: 'galaxy-etf', name: '갤럭시 인덱스 ETF', symbol: 'GX100', category: 'ETF', price: 10_207, changeRate: -0.1, trend: [16, 15, 17, 13, 15, 11, 14, 10, 12, 8, 10, 9] },
  { id: 'frontier-etf', name: '프런티어 테크 ETF', symbol: 'FTEC', category: 'ETF', price: 14_520, changeRate: 1.3, trend: [5, 9, 7, 13, 10, 16, 14, 20, 17, 23, 21, 26] },
]

export const selectedAsset = assets[0]

export const selectedAssetDetail: AssetDetailData = {
  description: '항성 에너지를 채굴하고 공급하는 거래소 대표 우량주',
  high: 98_400,
  low: 84_200,
  quantity: 20,
  profit: 264_000,
  history: [
    { month: 0, price: 98_400 }, { month: 1, price: 93_600 },
    { month: 2, price: 97_000 }, { month: 3, price: 91_200 },
    { month: 4, price: 88_400 }, { month: 5, price: 86_000 },
    { month: 6, price: 84_200 },
  ],
  chartEvent: { month: 2, label: '태양 폭풍' },
}

export const marketOverview = {
  index: 1_020.7,
  changeRate: -0.1,
  sentiment: '혼조세',
  gainers: ['orora', 'solar', 'starshield'],
  losers: ['meteor', 'nebula', 'orbital'],
}

export const marketEvent = {
  title: '운석 충돌 경보',
  description: '3개월 뒤 낙하 예정. 자원·건설 섹터 호재, 여행 섹터 악재 예상',
  countdown: '3개월 후',
}

export const tradePreview = {
  quantity: 1,
  availableQuantity: 78,
  estimatedAmount: 84_200,
  cashAfterTrade: 6_545_800,
}

export const portfolioHoldings: PortfolioHolding[] = [
  { assetId: 'cosmo', quantity: 20, averagePrice: 71_000, valuation: 1_684_000, profit: 264_000, returnRate: 18.59, allocation: 15.76 },
  { assetId: 'meteor', quantity: 100, averagePrice: 19_500, valuation: 2_370_000, profit: 420_000, returnRate: 21.54, allocation: 22.18 },
]
