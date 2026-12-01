import type { NewsEvent } from '../types/game.ts'

export const questEvents: NewsEvent[] = [{
  id: 'q01', grade: 1, questEvent: true, cashDelta: 500_000,
  title: '성간 투자 프로젝트 초청',
  image: new URL('../../image_all/quest_stellar-investment-invitation.png', import.meta.url).href,
  description: '첫 자산 목표를 달성한 투자자에게 성간 공동 투자 프로젝트의 초청장이 도착했습니다. 기술·건설·외계 교류 산업이 상승하고 참여 지원금 50만 원이 지급됩니다.',
  effects: [{ category: '기술', rate: 0.12 }, { category: '건설', rate: 0.10 }, { category: '외계 교류', rate: 0.10 }],
}, {
  id: 'q02', grade: 1, questEvent: true, cashDelta: 300_000,
  title: '항성 에너지 투자 협약',
  image: new URL('../../image_all/quest_stellar-energy-pact.png', import.meta.url).href,
  description: '첫 자산 목표를 달성한 투자자들이 항성 발전소의 공동 투자 협약을 체결했습니다. 에너지·기술 산업이 성장하지만 기존 자원 수요는 줄어듭니다. 참여 지원금 30만 원이 지급됩니다.',
  effects: [{ category: '에너지', rate: 0.12 }, { category: '기술', rate: 0.08 }, { category: '자원', rate: -0.04 }],
}, {
  id: 'q03', grade: 1, questEvent: true, cashDelta: 200_000,
  title: '궤도 재생 의료 특구',
  image: new URL('../../image_all/quest_orbital-medical-district.png', import.meta.url).href,
  description: '첫 자산 목표를 달성한 투자자의 자금으로 궤도 재생 의료 특구가 조성됩니다. 바이오·건설·여행 산업이 성장하고 참여 지원금 20만 원이 지급됩니다.',
  effects: [{ category: '바이오', rate: 0.14 }, { category: '건설', rate: 0.08 }, { category: '여행', rate: 0.05 }],
}, {
  id: 'q04', grade: 1, questEvent: true, cashDelta: 250_000,
  title: '심우주 자원 공동 개발',
  image: new URL('../../image_all/quest_deep-space-resource-project.png', import.meta.url).href,
  description: '첫 자산 목표를 달성한 투자자에게 심우주 광산 공동 개발 참여권이 주어집니다. 자원·에너지·건설 산업이 성장하고 탐사 지원금 25만 원이 지급됩니다.',
  effects: [{ category: '자원', rate: 0.13 }, { category: '에너지', rate: 0.08 }, { category: '건설', rate: 0.07 }],
}, {
  id: 'q05', grade: 1, questEvent: true, cashDelta: 200_000,
  title: '웜홀 관광 노선 개통',
  image: new URL('../../image_all/quest_wormhole-tourism-route.png', import.meta.url).href,
  description: '첫 자산 목표를 달성한 투자자의 공동 투자로 웜홀 관광 노선이 개통됩니다. 여행·외계 교류·엔터 산업이 성장하고 노선 개통 지원금 20만 원이 지급됩니다.',
  effects: [{ category: '여행', rate: 0.14 }, { category: '외계 교류', rate: 0.08 }, { category: '엔터', rate: 0.08 }],
}, {
  id: 'q06', grade: 1, questEvent: true, cashDelta: 250_000,
  title: '행성 방위 기술 교류',
  image: new URL('../../image_all/quest_planetary-defense-exchange.png', import.meta.url).href,
  description: '첫 자산 목표를 달성한 투자자들이 행성 방위 기술 교류에 참여합니다. 공동 방위 연구로 방산·기술·외계 교류 산업이 성장하고 연구 지원금 25만 원이 지급됩니다.',
  effects: [{ category: '방산', rate: 0.13 }, { category: '기술', rate: 0.08 }, { category: '외계 교류', rate: 0.06 }],
}]
