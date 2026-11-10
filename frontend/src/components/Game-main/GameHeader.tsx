import type { gameSummary } from '../../data/mockGameData'
import { formatWon } from './formatters'
import PixelIcon from './PixelIcon'
import PriceChange from './PriceChange'

export default function GameHeader({ summary }: { summary: typeof gameSummary }) {
  return (
    <header className="game-header game-panel">
      <div className="game-brand">
        <PixelIcon name="planet" className="brand-planet" />
        <div><h1>GALAXY EXCHANGE</h1><p>갤럭시 증권거래소</p></div>
      </div>
      <dl className="header-stats">
        <div className="header-stat"><dt>CASH <span>보유 현금</span></dt><dd>{formatWon(summary.cash)}</dd></div>
        <div className="header-stat"><dt>ASSETS <span>총자산</span></dt><dd>{formatWon(summary.totalAssets)}</dd></div>
        <div className="header-stat return-stat"><dt>RETURN <span>수익률</span></dt><dd><PriceChange rate={summary.returnRate} digits={2} /></dd></div>
      </dl>
      <div className="month-status">
        <div className="month-label">MONTH <strong>{String(summary.currentMonth).padStart(2, '0')}<span> / {summary.totalMonths}</span></strong></div>
        <progress value={summary.currentMonth} max={summary.totalMonths} aria-label={`${summary.totalMonths}개월 중 ${summary.currentMonth}개월 진행`} />
      </div>
      <button className="next-month-button" type="button" aria-disabled="true"><span>NEXT MONTH</span><PixelIcon name="arrow" /></button>
    </header>
  )
}
