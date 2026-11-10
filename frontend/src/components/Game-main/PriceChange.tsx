import { formatRate } from './formatters'

export default function PriceChange({ rate, digits = 1, className = '' }: { rate: number; digits?: number; className?: string }) {
  const displayRate = Number(rate.toFixed(digits))
  const direction = displayRate > 0 ? 'up' : displayRate < 0 ? 'down' : 'flat'

  return (
    <span className={`price-change ${direction} ${className}`} aria-label={`${displayRate === 0 ? '변동 없음' : displayRate > 0 ? '상승' : '하락'} ${formatRate(displayRate, digits)}`}>
      <span aria-hidden="true">{displayRate > 0 ? '▲' : displayRate < 0 ? '▼' : '―'}</span>
      {formatRate(displayRate, digits)}
    </span>
  )
}
