const numberFormatter = new Intl.NumberFormat('ko-KR')

export const formatNumber = (value: number) => numberFormatter.format(value)
export const formatWon = (value: number) => `₩ ${formatNumber(value)}`
export const formatSignedWon = (value: number) => `${value >= 0 ? '+' : '−'}${formatWon(Math.abs(value))}`
export const formatRate = (value: number, digits = 1) => `${Math.abs(value).toFixed(digits)}%`
