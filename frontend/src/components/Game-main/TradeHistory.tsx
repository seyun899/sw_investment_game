import type { GameAsset, GameTrade } from '../../types/game'
import { formatNumber, formatWon } from './formatters'

export default function TradeHistory({ trades, assets }: { trades: GameTrade[]; assets: GameAsset[] }) {
  if (trades.length === 0) return <div className="empty-portfolio" role="status">아직 거래 내역이 없습니다. 첫 매수 후 거래 기록을 확인할 수 있습니다.</div>
  return (
    <div className="portfolio-table-scroll" tabIndex={0} role="region" aria-label="거래 내역 표">
      <table className="portfolio-table trade-history-table">
        <caption className="sr-only">월별 종목 거래 유형, 수량, 체결 단가와 거래 금액</caption>
        <thead>
          <tr>
            <th scope="col">거래 월</th>
            <th scope="col">종목</th>
            <th scope="col">구분</th>
            <th scope="col">수량</th>
            <th scope="col">체결 단가</th>
            <th scope="col">거래 금액</th>
          </tr>
        </thead>
        <tbody>
          {trades.map((trade) => {
            const asset = assets.find((item) => item.id === trade.assetId)
            return asset ? (
              <tr key={trade.id}>
                <th scope="row">{trade.month}개월</th>
                <td>
                  <span className="portfolio-asset-name">
                    <span className="category-square" data-category={asset.category} aria-hidden="true" />
                    {asset.name}
                  </span>
                </td>
                <td><span className={`trade-side-badge ${trade.side === 'buy' ? 'up' : 'down'}`}>{trade.side === 'buy' ? '매수' : '매도'}</span></td>
                <td>{formatNumber(trade.quantity)}주</td>
                <td>{formatWon(trade.price)}</td>
                <td>{formatWon(trade.totalAmount)}</td>
              </tr>
            ) : null
          })}
        </tbody>
      </table>
    </div>
  )
}
