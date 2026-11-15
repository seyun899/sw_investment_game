import type { NewsEvent } from '../types/game.ts'

// 원본 카드는 저장소 최상위 image_all에 보관하고 Vite가 배포 자산으로 포함합니다.
// URL은 렌더링 단계에서만 사용하므로 게임 상태 테스트에서도 같은 카탈로그를 사용합니다.
export const newsEvents: NewsEvent[] = [
  {
    id: 'alien-visit', grade: 1, title: '외계 사절단 공식 방문',
    image: new URL('../../../image_all/1_외계 사절단의 공식 방문.png', import.meta.url).href,
    description: '외계 사절단이 지구를 공식 방문했습니다. 기술·의학 교류가 시작되고, 방문 행사와 관광 상품이 주목받습니다.',
    effects: [{ category: '외계 교류', rate: 0.04 }, { category: '기술', rate: 0.035 }, { category: '바이오', rate: 0.03 }, { category: '여행', rate: 0.025 }, { category: '엔터', rate: 0.03 }],
  },
  {
    id: 'general-ai', grade: 1, title: '범용 AI 상용화',
    image: new URL('../../../image_all/1_범용 AI의 등장.png', import.meta.url).href,
    description: '다양한 업무를 수행하는 AI가 상용화됩니다. 산업 자동화와 데이터센터 투자가 늘고, 전력·방위·콘텐츠 분야의 수요가 증가합니다.',
    effects: [{ category: '기술', rate: 0.04 }, { category: '에너지', rate: 0.03 }, { category: '건설', rate: 0.025 }, { category: '방산', rate: 0.03 }, { category: '엔터', rate: 0.025 }],
  },
  {
    id: 'alien-virus', grade: 1, title: '외계 바이러스 확산',
    image: new URL('../../../image_all/1_외계 바이러스 확산 이벤트 카드.png', import.meta.url).href,
    description: '외계 바이러스가 지구 곳곳으로 확산됩니다. 치료제 개발 수요가 증가하고, 이동·공연·교역·건설 활동이 제한됩니다.',
    effects: [{ category: '바이오', rate: 0.04 }, { category: '여행', rate: -0.05 }, { category: '엔터', rate: -0.04 }, { category: '외계 교류', rate: -0.04 }, { category: '건설', rate: -0.03 }],
  },
  {
    id: 'solar-storm', grade: 1, title: '초강력 태양 폭풍',
    image: new URL('../../../image_all/1_초강력 태양 폭풍 카드.png', import.meta.url).href,
    description: '초강력 태양 폭풍이 지구를 강타했습니다. 전력망과 위성이 손상되고, 항공·통신·방위 체계에 차질이 발생합니다.',
    effects: [{ category: '에너지', rate: -0.05 }, { category: '기술', rate: -0.04 }, { category: '여행', rate: -0.04 }, { category: '방산', rate: -0.03 }, { category: '외계 교류', rate: -0.04 }],
  },
  {
    id: 'new-continent', grade: 1, title: '새로운 대륙 출현',
    image: new URL('../../../image_all/1등급_새로운 대륙.png', import.meta.url).href,
    description: '바다에서 새로운 대륙이 솟아올랐습니다. 자원 개발과 도시 건설이 시작되며 탐험 관광과 영토 방위 수요가 증가합니다.',
    effects: [{ category: '자원', rate: 0.04 }, { category: '건설', rate: 0.04 }, { category: '에너지', rate: 0.03 }, { category: '여행', rate: 0.03 }, { category: '방산', rate: 0.03 }],
  },
  {
    id: 'alien-invasion-declaration', grade: 1, title: '외계 문명, 지구 침공 선전포고',
    image: new URL('../../../image_all/1_외계 문명 지구 침공 선전포고.png', import.meta.url).href,
    description: '정체를 알 수 없는 외계 함대가 지구 궤도에 나타나 지구 연합에 항복을 요구하는 최후통첩을 보냈습니다. 각국은 방위 체계를 강화하고 우주 기지를 비상 가동하며, 지구와 외계 문명 간 교역과 외교는 급속히 얼어붙고 있습니다.',
    effects: [
      { category: '방산', rate: 0.05 },
      { category: '에너지', rate: 0.04 },
      { category: '건설', rate: 0.04 },
      { category: '외계 교류', rate: -0.05 },
      { category: '여행', rate: -0.04 },
      { category: '엔터', rate: -0.04 },
    ],
  },
  {
    id: 'city-renewal', grade: 2, title: '노후 도시 재건 사업 승인',
    image: new URL('../../../image_all/2_노후 도시 재건 사업 승인.png', import.meta.url).href,
    description: '노후 도시 재건 사업이 승인됐습니다. 대규모 건설 예산이 편성되어 건설 자재와 전력 수요가 증가합니다.',
    effects: [{ category: '건설', rate: 0.03 }, { category: '자원', rate: 0.025 }, { category: '에너지', rate: 0.02 }],
  },
  {
    id: 'lunar-mine', grade: 2, title: '달 희토류 광산 가동',
    image: new URL('../../../image_all/2_달 희토류 광산 가동.png', import.meta.url).href,
    description: '달의 희토류 광산이 가동을 시작했습니다. 채굴 장비와 전력 시설이 투입되고 우주 자원 개발이 본격화됩니다.',
    effects: [{ category: '자원', rate: 0.03 }, { category: '기술', rate: 0.025 }, { category: '에너지', rate: 0.02 }],
  },
  {
    id: 'thermal-metal', grade: 2, title: '화산에서 신물질 발견',
    image: new URL('../../../image_all/2_용암에서 발견된 열저장 금속.png', import.meta.url).href,
    description: '화산 분출물에서 에너지 신소재가 발견됩니다. 자원 개발에 대한 기대가 커지지만 화산재로 관광과 항공 운항이 중단됩니다.',
    effects: [{ category: '자원', rate: 0.03 }, { category: '에너지', rate: 0.025 }, { category: '여행', rate: -0.025 }],
  },
  {
    id: 'recycling-microbe', grade: 2, title: '폐기물 분해 미생물 상용화',
    image: new URL('../../../image_all/2_폐기물 분해 미생물 상용화.png', import.meta.url).href,
    description: '폐플라스틱 분해 미생물이 상용화됩니다. 바이오 산업과 원료 재활용이 확대되며 신규 자원과 화석연료 수요가 감소합니다.',
    effects: [{ category: '바이오', rate: 0.03 }, { category: '자원', rate: -0.02 }, { category: '에너지', rate: -0.02 }],
  },
  {
    id: 'fusion-power', grade: 2, title: '핵융합 발전 실증 성공',
    image: new URL('../../../image_all/2_핵융합 발전, 전력 공급 개시.png', import.meta.url).href,
    description: '핵융합 발전 실증에 성공했습니다. 발전과 제어 기술에 투자가 몰리고 기존 발전 연료의 수요 감소가 예상됩니다.',
    effects: [{ category: '에너지', rate: 0.03 }, { category: '기술', rate: 0.025 }, { category: '자원', rate: -0.02 }],
  },
  {
    id: 'rare-earth-ban', grade: 2, title: '희토류 수출 금지',
    image: new URL('../../../image_all/2_희토류 수출 금지.png', import.meta.url).href,
    description: '주요 수출국이 희토류 수출을 금지했습니다. 대체 공급업체의 가치는 오르지만 전자 장비와 무기 생산은 차질을 빚습니다.',
    effects: [{ category: '자원', rate: 0.03 }, { category: '기술', rate: -0.025 }, { category: '방산', rate: -0.025 }],
  },
  {
    id: 'aurora-tourism', grade: 3, title: '전 세계 오로라 관측 열풍',
    image: new URL('../../../image_all/3_전 세계 오로라 관광 열풍.png', import.meta.url).href,
    description: '세계 곳곳에서 오로라가 관측됩니다. 환상적인 하늘을 보려는 여행객이 늘며 오로라 관광 상품이 매진되고 있습니다.',
    effects: [{ category: '여행', rate: 0.02 }],
  },
  {
    id: 'platform-outage', grade: 3, title: '콘텐츠 플랫폼 전면 먹통',
    image: new URL('../../../image_all/3_콘텐츠 플랫폼 먹통 사태.png', import.meta.url).href,
    description: '대형 콘텐츠 플랫폼이 운영 실수로 멈췄습니다. 공연 중계와 유료 콘텐츠 판매가 중단되어 관련 엔터 기업에 손실이 발생합니다.',
    effects: [{ category: '엔터', rate: -0.02 }],
  },
  {
    id: 'alien-cure', grade: 3, title: '희귀 외계 감염 치료제 승인',
    image: new URL('../../../image_all/3_희귀 외계 감염 치료제 승인.png', import.meta.url).href,
    description: '희귀 외계 감염병 치료제가 승인됐습니다. 최초 치료제의 개발과 생산을 맡은 바이오 기업에 대한 기대가 높아집니다.',
    effects: [{ category: '바이오', rate: 0.02 }],
  },
  {
    id: 'energy-curfew', grade: 3, title: '행성 연합, 심야 절전 협약 발표',
    image: new URL('../../../image_all/3_행성 연합 심야 절전 협약.png', import.meta.url).href,
    description: '여러 행성이 심야 시간대 전력 사용을 줄이기로 합의했습니다. 에너지 기업의 단기 판매 전망이 낮아집니다.',
    effects: [{ category: '에너지', rate: -0.02 }],
  },
  {
    id: 'asteroid-strike', grade: 3, title: '소행성 광산 노동조합 전면 파업',
    image: new URL('../../../image_all/2_소행성 광산 노동조합 파업.png', import.meta.url).href,
    description: '안전 기준과 작업 시간 문제로 주요 소행성 광산의 채굴이 중단됐습니다. 원자재 공급 차질이 우려됩니다.',
    effects: [{ category: '자원', rate: -0.03 }],
  },
  {
    id: 'currency-adoption', grade: 3, title: '외계 문명, 지구 통화 결제망에 합류',
    image: new URL('../../../image_all/2_외계 문명 지구 통화 결제망 합류.png', import.meta.url).href,
    description: '한 외계 문명이 지구 통화를 공식 교역 수단으로 채택했습니다. 성간 결제망의 거래량 증가가 기대됩니다.',
    effects: [{ category: '외계 교류', rate: 0.03 }],
  },
  {
    id: 'modular-habitat', grade: 3, title: '저중력 조립식 거주 모듈 안전 인증 통과',
    image: new URL('../../../image_all/2_저중력 조립식 거주 모듈 안전 인증.png', import.meta.url).href,
    description: '조립 시간을 크게 줄인 우주 거주 모듈이 정식 인증을 받았습니다. 신규 기지 건설 계약이 기대됩니다.',
    effects: [{ category: '건설', rate: 0.03 }],
  },
  {
    id: 'defense-drill', grade: 3, title: '행성 방위 훈련, 모의 침공 차단 실패',
    image: new URL('../../../image_all/3_행성 방위 훈련 모의 침공 차단 실패.png', import.meta.url).href,
    description: '합동 방위 훈련에서 방어망의 취약점이 드러났습니다. 관련 체계의 긴급 보완 논의가 시작됩니다.',
    effects: [{ category: '방산', rate: -0.02 }],
  },
  {
    id: 'quantum-communication', grade: 3, title: '양자 암호 통신, 성간 거리 전송 성공',
    image: new URL('../../../image_all/2_양자 암호 통신 성간 거리 전송 성공.png', import.meta.url).href,
    description: '양자 암호 메시지를 성간 거리에서 손실 없이 전달하는 데 성공해 차세대 통신 기술에 관심이 쏠립니다.',
    effects: [{ category: '기술', rate: 0.03 }],
  },
  {
    id: 'zero-g-sports-league', grade: 2, title: '무중력 행성 간 스포츠 리그 출범',
    image: new URL('../../../image_all/3_무중력 행성 간 스포츠 리그 출범.png', import.meta.url).href,
    description: '각 행성 거주지를 대표하는 팀이 참가하는 무중력 스포츠 리그가 시작됩니다. 경기 중계와 관람 여행, 경기장 전력 수요가 늘어납니다.',
    effects: [{ category: '엔터', rate: 0.02 }, { category: '여행', rate: 0.02 }, { category: '에너지', rate: 0.02 }],
  },
  {
    id: 'asteroid-deflection-test', grade: 2, title: '소행성 충돌 편향 실험 성공',
    image: new URL('../../../image_all/3_소행성 충돌 편향 실험 성공.png', import.meta.url).href,
    description: '무인 시험선이 소행성의 궤도를 바꾸는 데 성공했습니다. 행성 방위와 우주 관측 기술의 중요성이 커집니다.',
    effects: [{ category: '방산', rate: 0.02 }, { category: '기술', rate: 0.02 }, { category: '에너지', rate: 0.02 }],
  },
]
