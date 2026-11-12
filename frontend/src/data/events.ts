import type { MarketEvent } from '../types/game'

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
