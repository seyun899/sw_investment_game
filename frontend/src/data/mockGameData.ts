export type AssetCategory =
  | '에너지' | '바이오' | '자원' | '외계 교류' | '여행' | '건설' | '보험' | '기술' | 'ETF'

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
  history: PricePoint[]
  chartEvent?: { month: number; label: string }
}

export interface MockTrade {
  id: string
  month: number
  assetId: string
  side: TradeSide
  quantity: number
  price: number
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

export const assetCategories: AssetFilter[] = [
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

function mockDetail(
  description: string,
  prices: number[],
  chartEvent?: AssetDetailData['chartEvent'],
): AssetDetailData {
  return {
    description,
    history: prices.map((price, month) => ({ month, price })),
    chartEvent,
  }
}

// 종목별로 고정된 예시 이력입니다. 현재가와 마지막 이력의 가격을 일치시킵니다.
export const assetDetails: Record<string, AssetDetailData> = {
  cosmo: mockDetail('항성 에너지를 채굴하고 공급하는 거래소 대표 우량주', [98_400, 93_600, 97_000, 91_200, 88_400, 86_000, 84_200], { month: 2, label: '태양 폭풍' }),
  solar: mockDetail('궤도 위 태양광 발전소를 운영하는 친환경 에너지 기업', [37_000, 38_500, 37_800, 40_000, 39_200, 39_484, 41_300]),
  fusion: mockDetail('차세대 핵융합 발전 설비를 개발하는 에너지 기업', [121_000, 126_000, 123_000, 131_000, 127_000, 128_887, 128_500]),
  nebula: mockDetail('우주 환경에 적응하는 신약을 연구하는 바이오 기업', [175_000, 171_000, 168_000, 172_000, 165_000, 162_669, 156_000]),
  geno: mockDetail('유전자 치료와 장기 우주 체류 의료 기술 전문 기업', [78_000, 76_000, 77_500, 74_000, 75_000, 72_910, 72_400]),
  meteor: mockDetail('운석에서 희귀 광물을 채굴하는 우주 자원 기업', [19_500, 21_000, 19_500, 22_800, 24_000, 24_791, 23_700]),
  asteroid: mockDetail('소행성 금속 자원을 정제하고 공급하는 자원 기업', [52_000, 54_000, 53_000, 56_000, 55_000, 57_972, 58_900]),
  crystal: mockDetail('고순도 우주 크리스탈을 채굴하는 특수 자원 기업', [30_000, 31_500, 31_000, 33_000, 32_500, 34_704, 34_600]),
  orora: mockDetail('은하 오로라 관측과 우주 관광 상품을 운영하는 기업', [52_000, 55_000, 54_000, 60_000, 58_000, 63_902, 67_800]),
  orbital: mockDetail('행성 사이를 연결하는 항공 우편과 여객 운송 기업', [108_000, 104_000, 106_000, 99_000, 101_000, 96_781, 93_200]),
  stardust: mockDetail('성간 여행과 휴양 행성 투어를 기획하는 관광 기업', [40_000, 42_000, 41_000, 44_000, 43_000, 45_059, 45_600]),
  alien: mockDetail('다양한 외계 문명과 자원 및 기술을 교역하는 기업', [98_000, 102_000, 100_000, 108_000, 105_000, 110_314, 112_300]),
  'first-contact': mockDetail('외계 문명과의 첫 교류를 지원하는 통신 전문 기업', [88_000, 84_000, 86_000, 81_000, 82_000, 77_429, 76_500]),
  nova: mockDetail('우주 기지와 행성 기반 시설을 건설하는 기업', [32_000, 34_000, 33_000, 36_000, 35_000, 37_451, 38_200]),
  lunar: mockDetail('달과 주변 행성의 거주 시설을 개발하는 건설 기업', [49_000, 51_000, 50_000, 53_000, 52_000, 54_365, 54_800]),
  starshield: mockDetail('우주 항해와 행성 재난 위험을 보장하는 보험 기업', [55_000, 57_000, 56_000, 59_000, 58_000, 60_763, 62_100]),
  quantum: mockDetail('양자 컴퓨터와 성간 연산 인프라를 개발하는 기술 기업', [158_000, 165_000, 162_000, 175_000, 170_000, 180_569, 184_000]),
  'cosmic-ai': mockDetail('우주 탐사와 자율 항해를 위한 인공지능 전문 기업', [112_000, 108_000, 110_000, 104_000, 106_000, 98_986, 97_600]),
  'galaxy-etf': mockDetail('갤럭시 시장의 주요 기업에 분산 투자하는 지수 ETF', [10_000, 10_100, 10_050, 10_300, 10_150, 10_217, 10_207]),
  'frontier-etf': mockDetail('우주 개척과 차세대 기술 기업에 투자하는 테마 ETF', [12_500, 13_000, 12_800, 13_700, 13_400, 14_334, 14_520]),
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

export const portfolioHoldings: PortfolioHolding[] = [
  { assetId: 'cosmo', quantity: 20, averagePrice: 71_000, valuation: 1_684_000, profit: 264_000, returnRate: 18.59, allocation: 15.76 },
  { assetId: 'meteor', quantity: 100, averagePrice: 19_500, valuation: 2_370_000, profit: 420_000, returnRate: 21.54, allocation: 22.18 },
]

// 기존 보유분에 대응하는 표시용 거래 내역이며, UI 조작으로 추가되지 않습니다.
export const mockTrades: MockTrade[] = [
  { id: 'trade-2', month: 2, assetId: 'meteor', side: 'buy', quantity: 100, price: 19_500 },
  { id: 'trade-1', month: 1, assetId: 'cosmo', side: 'buy', quantity: 20, price: 71_000 },
]
