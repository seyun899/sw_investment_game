const numberFormatter = new Intl.NumberFormat('ko-KR', { maximumFractionDigits: 0 })

export const formatNumber = (value: number) => numberFormatter.format(value)
export const formatWon = (value: number) => `₩ ${formatNumber(value)}`
export const formatSignedWon = (value: number) => {
  const rounded = Math.round(Math.abs(value))
  return `${rounded === 0 || value >= 0 ? '+' : '−'}${formatWon(rounded)}`
}
export const formatRate = (value: number, digits = 1) => `${Math.abs(value).toFixed(digits)}%`
export const formatPercent = (value: number) => `${value.toFixed(2)}%`
