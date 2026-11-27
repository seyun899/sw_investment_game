import type { AugmentOption } from '../types/game.ts'

export function getAugmentPresentation(augment: AugmentOption) {
  const cash = augment.effectType === 'CASH_BONUS'
  const all = augment.effectType === 'ALL_RATE_BONUS'
  const theme = cash ? 'gold' : all ? 'cyan'
    : augment.targetCategory === '바이오' ? 'green'
      : augment.targetCategory === '에너지' ? 'amber'
        : augment.targetCategory === '외계 교류' ? 'violet' : 'blue'
  return {
    theme,
    icon: cash ? 'grant' : all ? 'orbit' : augment.targetCategory === '바이오' ? 'bio'
      : augment.targetCategory === '에너지' ? 'energy' : augment.targetCategory === '외계 교류' ? 'orbit' : 'chip',
    type: cash ? '즉시 지원' : all ? '시장 강화' : '산업 강화',
    target: cash ? '투자 자금' : all ? '전체 종목' : augment.targetCategory ?? '대상 산업',
    value: `${Number(augment.value) >= 0 ? '+' : ''}${cash
      ? Number(augment.value).toLocaleString('ko-KR')
      : Number((Number(augment.value) * 100).toFixed(2)).toLocaleString('ko-KR')}`,
    unit: cash ? '원' : '%p',
    caption: cash ? '즉시 지급' : '변동률 보너스',
    duration: cash ? '선택 즉시 적용' : `${augment.durationMonths}회 결산 동안`,
    description: cash ? '다음 투자에 사용할 자금을 즉시 받습니다.'
      : all ? '모든 종목에 추가 상승 효과를 부여합니다.'
        : `${augment.targetCategory ?? '대상 산업'} 종목에 추가 상승 효과를 부여합니다.`,
  }
}
