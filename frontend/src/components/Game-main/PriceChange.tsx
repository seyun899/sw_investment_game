import { formatRate } from './formatters'

export default function PriceChange({ rate, digits = 1, className = '' }: { rate: number; digits?: number; className?: string }) {
  const direction = rate > 0 ? 'up' : rate < 0 ? 'down' : 'flat'

  return (
    <span className={`price-change ${direction} ${className}`} aria-label={`${rate >= 0 ? '상승' : '하락'} ${formatRate(rate, digits)}`}>
      <span aria-hidden="true">{rate > 0 ? '▲' : rate < 0 ? '▼' : '―'}</span>
      {formatRate(rate, digits)}
    </span>
  )
}
