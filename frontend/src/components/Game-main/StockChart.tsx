import { useId } from 'react'
import type { AssetDetailData, PricePoint } from '../../data/mockGameData'
import { formatNumber } from './formatters'

interface StockChartProps {
  history: PricePoint[]
  assetName: string
  chartEvent?: AssetDetailData['chartEvent']
  changeRate: number
}

export default function StockChart({ history, assetName, chartEvent, changeRate }: StockChartProps) {
  const gradientId = useId()
  const titleId = useId()
  const descriptionId = useId()
  const chart = { left: 24, right: 614, top: 28, bottom: 220 }
  const prices = history.map((point) => point.price)
  const minPrice = Math.min(...prices)
  const maxPrice = Math.max(...prices)
  const priceRange = maxPrice - minPrice || 1
  const points = history.map((point, index) => ({
    x: chart.left + (index / Math.max(history.length - 1, 1)) * (chart.right - chart.left),
    y: chart.bottom - ((point.price - minPrice) / priceRange) * (chart.bottom - chart.top),
    ...point,
  }))
  const line = points.map((point) => `${point.x},${point.y}`).join(' ')
  const area = `${chart.left},236 ${line} ${chart.right},236`
  const eventPoint = chartEvent && points.find((point) => point.month === chartEvent.month)

  return (
    <div className={`stock-chart ${changeRate >= 0 ? 'chart-up' : 'chart-down'}`}>
      <svg viewBox="0 0 640 268" role="img" aria-labelledby={`${titleId} ${descriptionId}`}>
        <title id={titleId}>{assetName} 월별 가격 변동</title>
        <desc id={descriptionId}>
          {history.map((point) => `${point.month}개월 ${formatNumber(point.price)}원`).join(', ')}.
          {eventPoint && chartEvent && ` ${chartEvent.month}개월에 ${chartEvent.label} 발생.`}
        </desc>
        <defs><linearGradient id={gradientId} x1="0" x2="0" y1="0" y2="1"><stop offset="0%" stopColor="currentColor" stopOpacity="0.2" /><stop offset="100%" stopColor="currentColor" stopOpacity="0.025" /></linearGradient></defs>
        {[28, 80, 132, 184, 236].map((y) => <line className="chart-gridline" x1="0" x2="640" y1={y} y2={y} key={y} />)}
        {points.map((point) => <line className="chart-gridline chart-gridline-vertical" x1={point.x} x2={point.x} y1="0" y2="236" key={point.month} />)}
        <polygon points={area} fill={`url(#${gradientId})`} />
        <polyline points={line} fill="none" stroke="currentColor" strokeWidth="2.8" strokeLinejoin="miter" />
        <text className="chart-price-label" x="10" y="16">{formatNumber(maxPrice)}</text>
        <text className="chart-price-label" x="10" y="229">{formatNumber(minPrice)}</text>
        {eventPoint && chartEvent && <g className="chart-event"><line x1={eventPoint.x} x2={eventPoint.x} y1={eventPoint.y + 5} y2="236" /><rect x={eventPoint.x - 5} y={eventPoint.y - 5} width="10" height="10" /><text x={eventPoint.x + 12} y={eventPoint.y + 5}>{chartEvent.label}</text></g>}
        <rect className="chart-endpoint" x={chart.right - 3} y={points[points.length - 1].y - 3} width="6" height="6" />
        {points.map((point) => <text className="chart-month-label" x={point.x} y="257" textAnchor="middle" key={point.month}>{point.month === 0 ? '시작' : `${point.month}개월`}</text>)}
      </svg>
    </div>
  )
}
