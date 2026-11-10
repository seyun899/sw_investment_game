import type { AssetDetailData, AssetFilter, GameAsset, MarketEvent } from '../types/game'

export type { AssetCategory, AssetDetailData, AssetFilter, GameAsset, GameTrade, PortfolioHolding, PricePoint, TradeSide } from '../types/game'

export const gameConfig = { initialCash: 10_000_000, totalMonths: 12 }

export const assetCategories: AssetFilter[] = [
  '전체', '에너지', '바이오', '자원', '외계 교류', '여행', '건설', '보험', '기술', 'ETF',
]

const assetCatalog: Array<Omit<GameAsset, 'changeRate' | 'trend'>> = [
  { id: 'cosmo', name: '코스모 에너지', symbol: 'CSME', category: '에너지', price: 84_200 },
  { id: 'solar', name: '솔라 플레이 파워', symbol: 'SLPW', category: '에너지', price: 41_300 },
  { id: 'fusion', name: '핵융합 공사', symbol: 'FUSN', category: '에너지', price: 128_500 },
  { id: 'nebula', name: '네뷸라 바이오', symbol: 'NEBA', category: '바이오', price: 156_000 },
  { id: 'geno', name: '제노 메디컬', symbol: 'GNMD', category: '바이오', price: 72_400 },
  { id: 'meteor', name: '운석 광업', symbol: 'MTRM', category: '자원', price: 23_700 },
  { id: 'asteroid', name: '아스테로이드 메탈', symbol: 'ASTM', category: '자원', price: 58_900 },
  { id: 'crystal', name: '크리스탈 채굴', symbol: 'CRYM', category: '자원', price: 34_600 },
  { id: 'orora', name: '오로라 관광', symbol: 'AURA', category: '여행', price: 67_800 },
  { id: 'orbital', name: '오비탈 항우정', symbol: 'ORBT', category: '여행', price: 93_200 },
  { id: 'stardust', name: '스타더스트 여행', symbol: 'SDST', category: '여행', price: 45_600 },
  { id: 'alien', name: '안드로메다 교역', symbol: 'ANDT', category: '외계 교류', price: 112_300 },
  { id: 'first-contact', name: '퍼스트 콘택트', symbol: 'FSTC', category: '외계 교류', price: 76_500 },
  { id: 'nova', name: '노바 건설', symbol: 'NOVA', category: '건설', price: 38_200 },
  { id: 'lunar', name: '루나 해비타트', symbol: 'LUNA', category: '건설', price: 54_800 },
  { id: 'starshield', name: '스타실드 보험', symbol: 'SHLD', category: '보험', price: 62_100 },
  { id: 'quantum', name: '퀀텀 코어', symbol: 'QNTM', category: '기술', price: 184_000 },
  { id: 'cosmic-ai', name: '코스믹 AI', symbol: 'CSAI', category: '기술', price: 97_600 },
  { id: 'galaxy-etf', name: '갤럭시 인덱스 ETF', symbol: 'GX100', category: 'ETF', price: 10_207 },
  { id: 'frontier-etf', name: '프런티어 테크 ETF', symbol: 'FTEC', category: 'ETF', price: 14_520 },
]

// 종목과 시작 가격을 유지하되, 이전 시안의 가상 보유분·과거 이력은 주입하지 않습니다.
export const assets: GameAsset[] = assetCatalog.map((asset) => ({
  ...asset, changeRate: 0, trend: [asset.price],
}))

export const assetDetails: Record<string, AssetDetailData> = {
  cosmo: { description: '항성 에너지를 채굴하고 공급하는 거래소 대표 우량주' },
  solar: { description: '궤도 위 태양광 발전소를 운영하는 친환경 에너지 기업' },
  fusion: { description: '차세대 핵융합 발전 설비를 개발하는 에너지 기업' },
  nebula: { description: '우주 환경에 적응하는 신약을 연구하는 바이오 기업' },
  geno: { description: '유전자 치료와 장기 우주 체류 의료 기술 전문 기업' },
  meteor: { description: '운석에서 희귀 광물을 채굴하는 우주 자원 기업' },
  asteroid: { description: '소행성 금속 자원을 정제하고 공급하는 자원 기업' },
  crystal: { description: '고순도 우주 크리스탈을 채굴하는 특수 자원 기업' },
  orora: { description: '은하 오로라 관측과 우주 관광 상품을 운영하는 기업' },
  orbital: { description: '행성 사이를 연결하는 항공 우편과 여객 운송 기업' },
  stardust: { description: '성간 여행과 휴양 행성 투어를 기획하는 관광 기업' },
  alien: { description: '다양한 외계 문명과 자원 및 기술을 교역하는 기업' },
  'first-contact': { description: '외계 문명과의 첫 교류를 지원하는 통신 전문 기업' },
  nova: { description: '우주 기지와 행성 기반 시설을 건설하는 기업' },
  lunar: { description: '달과 주변 행성의 거주 시설을 개발하는 건설 기업' },
  starshield: { description: '우주 항해와 행성 재난 위험을 보장하는 보험 기업' },
  quantum: { description: '양자 컴퓨터와 성간 연산 인프라를 개발하는 기술 기업' },
  'cosmic-ai': { description: '우주 탐사와 자율 항해를 위한 인공지능 전문 기업' },
  'galaxy-etf': { description: '갤럭시 시장의 주요 기업에 분산 투자하는 지수 ETF' },
  'frontier-etf': { description: '우주 개척과 차세대 기술 기업에 투자하는 테마 ETF' },
}

export const initialMarketEvent: MarketEvent = {
  title: '갤럭시 시장 개장',
  description: '1,000만 원으로 투자를 시작하세요. 월 진행 시 시연용 가격과 이벤트가 갱신됩니다.',
  countdown: '1개월',
}

// 가격에 효과를 적용하지 않는 시연용 안내입니다. 실제 이벤트 정책은 서버에서 결정합니다.
export const mockMarketEvents: Array<Omit<MarketEvent, 'countdown'>> = [
  { title: '우주 에너지 포럼 개최', description: '에너지 기업들의 신규 기술이 공개됐습니다. 이번 달 시장 가격을 확인하세요.' },
  { title: '성간 물류 동향 발표', description: '새로운 교역 항로에 관심이 모이고 있습니다. 투자 자산의 변화를 살펴보세요.' },
  { title: '은하 기술 박람회 개막', description: '차세대 기술 기업들의 소식이 전해졌습니다. 이번 달 투자 전략을 점검하세요.' },
  { title: '우주 산업 보고서 공개', description: '주요 산업의 전망이 발표됐습니다. 보유 자산과 현금 비중을 확인하세요.' },
]
