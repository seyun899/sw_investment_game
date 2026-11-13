import type { AssetDetailData, AssetFilter, GameAsset, MarketEvent } from '../types/game'

export type { AssetCategory, AssetDetailData, AssetFilter, GameAsset, GameTrade, PortfolioHolding, PricePoint, TradeSide } from '../types/game'

export const gameConfig = { initialCash: 10_000_000, totalMonths: 12 }

export const assetCategories: AssetFilter[] = [
  '전체', '에너지', '바이오', '자원', '외계 교류', '여행', '건설', '방산', '엔터', '기술', 'ETF',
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
  { id: 'starshield', name: '스타실드 디펜스', symbol: 'SHLD', category: '방산', price: 62_100 },
  { id: 'orbit-defense', name: '오비트 방산', symbol: 'OBDF', category: '방산', price: 88_700 },
  { id: 'starlight', name: '스타라이트 엔터', symbol: 'STLE', category: '엔터', price: 47_200 },
  { id: 'galaxy-media', name: '갤럭시 미디어', symbol: 'GXMD', category: '엔터', price: 31_800 },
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
  starshield: { description: '행성 방어 시스템과 우주 함선용 보호막을 개발하는 방산 기업' },
  'orbit-defense': { description: '궤도 감시 위성과 자율 방위 드론을 제작하는 방산 기업' },
  starlight: { description: '은하 아이돌과 홀로그램 공연을 기획하는 엔터테인먼트 기업' },
  'galaxy-media': { description: '성간 스트리밍과 실감형 콘텐츠를 제공하는 미디어 기업' },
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
