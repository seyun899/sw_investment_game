import type { CSSProperties } from 'react'
import type { GameAsset, GameSummary, GameTrade, PortfolioHolding } from '../../types/game'
import type { PortfolioTab } from '../../pages/Game-main/gameUi'
import { formatNumber, formatPercent, formatSignedWon, formatWon } from './formatters'
import PriceChange from './PriceChange'
import TradeHistory from './TradeHistory'

interface PortfolioPanelProps {
  holdings: PortfolioHolding[]
  assets: GameAsset[]
  summary: GameSummary
  trades: GameTrade[]
  activeTab: PortfolioTab
  onSelectTab: (tab: PortfolioTab) => void
  selectedAssetId?: string | null
  onSelectAsset: (assetId: string) => void
}

export default function PortfolioPanel({ holdings, assets, summary, trades, activeTab, onSelectTab, selectedAssetId, onSelectAsset }: PortfolioPanelProps) {
  return (
    <section className="portfolio-panel game-panel" aria-labelledby="portfolio-heading">
      <div className="portfolio-heading">
        <div className="portfolio-tabs" role="group" aria-label="포트폴리오 보기">
          <h2 id="portfolio-heading">
            <button className={`panel-tab ${activeTab === 'holdings' ? 'is-active' : ''}`} type="button" aria-pressed={activeTab === 'holdings'} onClick={() => onSelectTab('holdings')}>내 포트폴리오</button>
          </h2>
          <button className={`panel-tab ${activeTab === 'history' ? 'is-active' : ''}`} type="button" aria-pressed={activeTab === 'history'} onClick={() => onSelectTab('history')}>거래 내역</button>
        </div>
        <span className="holding-count">{activeTab === 'holdings' ? '보유 종목' : '거래 건수'} <strong>{activeTab === 'holdings' ? holdings.length : trades.length}</strong></span>
      </div>
      {activeTab === 'holdings' ? holdings.length === 0 ? (
        <div className="empty-portfolio" role="status">아직 보유한 자산이 없습니다. 종목을 선택해 첫 투자를 시작하세요.</div>
      ) : (
      <div className="portfolio-table-scroll" tabIndex={0} role="region" aria-label="보유 종목 상세 표">
        <table className="portfolio-table">
          <caption className="sr-only">보유 종목별 수량, 평균 매입가, 현재가, 평가 금액, 평가손익과 수익률</caption>
          <thead><tr><th scope="col">종목</th><th scope="col">수량</th><th scope="col">평균 매입가</th><th scope="col">현재가</th><th scope="col">평가 금액</th><th scope="col">평가손익</th><th scope="col">수익률</th></tr></thead>
          <tbody>{holdings.map((holding) => {
            const asset = assets.find((item) => item.id === holding.assetId)
            return asset ? <tr key={holding.assetId}><th scope="row"><button type="button" className="portfolio-asset-name portfolio-asset-button" aria-label={`${asset.name} 상세 보기`} aria-pressed={selectedAssetId === asset.id} onClick={() => onSelectAsset(asset.id)}><span className="category-square" data-category={asset.category} aria-hidden="true" />{asset.name}<span className="portfolio-asset-link-hint" aria-hidden="true">↗</span></button></th><td>{formatNumber(holding.quantity)}주</td><td>{formatWon(holding.averagePrice)}</td><td>{formatWon(asset.price)}</td><td>{formatWon(holding.valuation)}</td><td className={holding.profit >= 0 ? 'up' : 'down'}>{formatSignedWon(holding.profit)}</td><td><PriceChange rate={holding.returnRate} digits={2} /></td></tr> : null
          })}</tbody>
        </table>
      </div>
      ) : <TradeHistory trades={trades} assets={assets} />}
      <div className="portfolio-footer">
        <div className="allocation" aria-label="총자산 구성 비중">
          <div className="allocation-bar" aria-hidden="true">
            <span className="allocation-cash" style={{ '--allocation': `${summary.cashAllocation}%` } as CSSProperties} />
            {holdings.map((holding) => <span className="allocation-asset" data-category={assets.find((asset) => asset.id === holding.assetId)?.category} style={{ '--allocation': `${holding.allocation}%` } as CSSProperties} key={holding.assetId} />)}
          </div>
          <ul className="allocation-legend">
            <li><span className="legend-square allocation-cash" />현금 {formatPercent(summary.cashAllocation)}</li>
            {holdings.map((holding) => {
              const asset = assets.find((item) => item.id === holding.assetId)
              return <li key={holding.assetId}><span className="legend-square allocation-asset" data-category={asset?.category} />{asset && <button type="button" className="portfolio-legend-button" aria-label={`${asset.name} 상세 보기`} onClick={() => onSelectAsset(asset.id)}>{asset.name}</button>} {formatPercent(holding.allocation)}</li>
            })}
          </ul>
        </div>
        <dl className="portfolio-totals"><div><dt>총 평가손익</dt><dd className={summary.holdingsProfit >= 0 ? 'up' : 'down'}>{formatSignedWon(summary.holdingsProfit)}</dd></div><div><dt>보유 자산 평가액</dt><dd>{formatWon(summary.holdingsValue)}</dd></div></dl>
      </div>
    </section>
  )
}
