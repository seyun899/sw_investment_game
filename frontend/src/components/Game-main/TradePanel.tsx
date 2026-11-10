import type { GameAsset, tradePreview } from '../../data/mockGameData'
import { formatNumber, formatWon } from './formatters'
import PixelIcon from './PixelIcon'

export default function TradePanel({ asset, preview }: { asset: GameAsset; preview: typeof tradePreview }) {
  return (
    <section className="trade-panel game-panel" aria-labelledby="trade-heading">
      <div className="panel-heading"><h2 id="trade-heading">TRADE</h2><span>현재가로 즉시 체결</span></div>
      <div className="trade-tabs" role="group" aria-label="거래 유형"><button type="button" className="buy-tab is-active" aria-pressed="true" aria-disabled="true">매수</button><button type="button" className="sell-tab" aria-pressed="false" aria-disabled="true">매도</button></div>
      <div className="quantity-controls">
        <div className="quantity-stepper"><button type="button" aria-label="거래 수량 줄이기" aria-disabled="true">−</button><label className="quantity-input"><span className="sr-only">거래 수량</span><input type="text" inputMode="numeric" value={preview.quantity} readOnly /><span>주</span></label><button type="button" aria-label="거래 수량 늘리기" aria-disabled="true">+</button></div>
        <div className="quantity-presets" role="group" aria-label="거래 수량 비율">{['25%', '50%', '최대'].map((label) => <button className="filter-button" type="button" aria-disabled="true" key={label}>{label}</button>)}</div>
        <span className="available-quantity">매수 가능 <strong>{preview.availableQuantity}주</strong></span>
      </div>
      <dl className="trade-summary"><div><dt>종목 단가</dt><dd>{formatWon(asset.price)}</dd></div><div><dt>예상 거래 금액 <span>· {formatNumber(preview.quantity)}주</span></dt><dd>{formatWon(preview.estimatedAmount)}</dd></div><div><dt>거래 후 보유 현금</dt><dd>{formatWon(preview.cashAfterTrade)}</dd></div></dl>
      <button className="trade-confirm-button" type="button" aria-disabled="true"><strong>BUY</strong><span>{asset.name} {preview.quantity}주 매수</span><PixelIcon name="arrow" /></button>
      <p className="trade-note"><span className="status-dot" />주문 전 수량과 예상 거래 금액을 확인하세요.</p>
    </section>
  )
}
