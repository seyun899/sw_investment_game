// 시연용 참가자 3명입니다. 내 기록은 현재 게임 상태로 계산합니다.
export const rankingPlayers: Array<{ id: string; nickname: string; tag: string; cash: number; quantities: Record<string, number> }> = [
  { id: 'luna', nickname: '루나트레이더', tag: '기술을 읽는 투자자', cash: 2_480_000, quantities: { quantum: 32, orora: 40 } },
  { id: 'nova', nickname: '노바헌터', tag: '우주 산업의 개척자', cash: 3_520_000, quantities: { starshield: 60, 'cosmic-ai': 30 } },
  { id: 'stella', nickname: '스텔라', tag: '차분하게, 멀리 보는 투자', cash: 4_200_000, quantities: { cosmo: 30, geno: 40 } },
]
