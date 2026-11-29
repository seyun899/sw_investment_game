import type { AssetDetailData, GameAsset, PortfolioHolding, PricePoint } from '../../data/mockGameData'
import type { ChartPeriod } from '../../pages/Game-main/gameUi'
import { formatNumber, formatSignedWon, formatWon } from './formatters'
import PriceChange from './PriceChange'
import StockChart from './StockChart'

interface AssetDetailProps {
  asset: GameAsset
  detail?: AssetDetailData
  holding?: PortfolioHolding
  history: PricePoint[]
  period: ChartPeriod
  onSelectPeriod: (period: ChartPeriod) => void
  onStartDanta: () => void
  dantaUsesMonth: number
  dantaDisabled?: boolean
}

const chartPeriods: Array<{ value: ChartPeriod; label: string }> = [
  { value: 3, label: '3개월' },
  { value: 6, label: '6개월' },
  { value: 'all', label: '전체' },
]

export default function AssetDetail({ asset, detail, holding, history, period, onSelectPeriod, onStartDanta, dantaUsesMonth, dantaDisabled = false }: AssetDetailProps) {
  const high = history.length > 0 ? Math.max(...history.map((point) => point.price)) : null
  const low = history.length > 0 ? Math.min(...history.map((point) => point.price)) : null
  const profit = holding?.profit ?? 0

  return (
    <section className="asset-detail game-panel" aria-labelledby="asset-detail-heading">
      <div className="asset-detail-heading">
        <div>
          <div className="asset-detail-name">
            <h2 id="asset-detail-heading" tabIndex={-1}>{asset.name}</h2>
            <span className="category-badge" data-category={asset.category}>{asset.category}</span>
          </div>
          {detail && <p>{detail.description}</p>}
        </div>
        <div className={`detail-price ${asset.changeRate >= 0 ? 'up' : 'down'}`}>
          <strong>{formatWon(asset.price)}</strong>
          <span><PriceChange rate={asset.changeRate} /> <span className="price-comparison">(전월 대비)</span></span>
        </div>
      </div>
      <div className="chart-toolbar">
        <span>{asset.symbol} <span className="toolbar-divider">/</span> 기간</span>
        <div className="chart-periods" role="group" aria-label="차트 표시 기간">
          {chartPeriods.map((option) => (
            <button
              className={`filter-button ${period === option.value ? 'is-active' : ''}`}
              type="button"
              aria-pressed={period === option.value}
              onClick={() => onSelectPeriod(option.value)}
              key={option.value}
            >
              {option.label}
            </button>
          ))}
        </div>
        <span className="chart-unit">단위: 원</span>
      </div>
      <StockChart history={history} assetName={asset.name} chartEvent={detail?.chartEvent} changeRate={asset.changeRate} />
      <dl className="detail-metrics">
        <div><dt>기간 최고가</dt><dd>{high === null ? '—' : formatWon(high)}</dd></div>
        <div><dt>기간 최저가</dt><dd>{low === null ? '—' : formatWon(low)}</dd></div>
        <div><dt>보유 수량</dt><dd>{formatNumber(holding?.quantity ?? 0)}<span>주</span></dd></div>
        <div><dt>평가손익</dt><dd className={profit >= 0 ? 'up' : 'down'}>{formatSignedWon(profit)}</dd></div>
      </dl>
      <div className="asset-danta-entry">
        <div><strong>종목 단타</strong><span>이번 달 남은 기회 {Math.max(0, 2 - dantaUsesMonth)}회</span></div>
        <button type="button" onClick={onStartDanta} disabled={dantaDisabled || dantaUsesMonth >= 2}>이 종목으로 단타</button>
      </div>
    </section>
  )
}
