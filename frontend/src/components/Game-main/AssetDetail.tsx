import type { AssetDetailData, GameAsset } from '../../data/mockGameData'
import { formatNumber, formatSignedWon, formatWon } from './formatters'
import PriceChange from './PriceChange'
import StockChart from './StockChart'

export default function AssetDetail({ asset, detail }: { asset: GameAsset; detail: AssetDetailData }) {
  return (
    <section className="asset-detail game-panel" aria-labelledby="asset-detail-heading">
      <div className="asset-detail-heading">
        <div><div className="asset-detail-name"><h2 id="asset-detail-heading">{asset.name}</h2><span className="category-badge" data-category={asset.category}>{asset.category}</span></div><p>{detail.description}</p></div>
        <div className="detail-price"><strong>{formatWon(asset.price)}</strong><span><PriceChange rate={asset.changeRate} /> <span className="price-comparison">(전월 대비)</span></span></div>
      </div>
      <div className="chart-toolbar"><span>{asset.symbol} <span className="toolbar-divider">/</span> 기간</span><div className="chart-periods" role="group" aria-label="차트 표시 기간">{['3개월', '6개월', '전체'].map((period) => <button className={`filter-button ${period === '전체' ? 'is-active' : ''}`} type="button" aria-pressed={period === '전체'} aria-disabled="true" key={period}>{period}</button>)}</div><span className="chart-unit">단위: 원</span></div>
      <StockChart history={detail.history} assetName={asset.name} chartEvent={detail.chartEvent} changeRate={asset.changeRate} />
      <dl className="detail-metrics"><div><dt>최고가</dt><dd>{formatWon(detail.high)}</dd></div><div><dt>최저가</dt><dd>{formatWon(detail.low)}</dd></div><div><dt>보유 수량</dt><dd>{formatNumber(detail.quantity)}<span>주</span></dd></div><div><dt>평가손익</dt><dd className={detail.profit >= 0 ? 'up' : 'down'}>{formatSignedWon(detail.profit)}</dd></div></dl>
    </section>
  )
}
