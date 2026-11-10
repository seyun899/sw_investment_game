import type { GameAsset, TradeSide } from '../../data/mockGameData'
import type { TradeEstimate } from '../../pages/Game-main/gameUi'
import { formatNumber, formatWon } from './formatters'
import PixelIcon from './PixelIcon'

interface TradePanelProps {
  asset: GameAsset
  preview: TradeEstimate
  side: TradeSide
  quantityInput: string
  onSelectSide: (side: TradeSide) => void
  onQuantityChange: (value: string) => void
}

export default function TradePanel({ asset, preview, side, quantityInput, onSelectSide, onQuantityChange }: TradePanelProps) {
  const isBuy = side === 'buy'
  const tradeLabel = isBuy ? '매수' : '매도'
  const noAvailableQuantity = preview.availableQuantity === 0

  return (
    <section className="trade-panel game-panel" aria-labelledby="trade-heading">
      <div className="panel-heading"><h2 id="trade-heading">TRADE</h2><span>거래 금액 미리보기</span></div>
      <div className="trade-tabs" role="group" aria-label="거래 유형">
        <button type="button" className={`buy-tab ${isBuy ? 'is-active' : ''}`} aria-pressed={isBuy} onClick={() => onSelectSide('buy')}>매수</button>
        <button type="button" className={`sell-tab ${!isBuy ? 'is-active' : ''}`} aria-pressed={!isBuy} onClick={() => onSelectSide('sell')}>매도</button>
      </div>
      <div className="quantity-controls">
        <div className="quantity-stepper">
          <button type="button" aria-label="거래 수량 줄이기" disabled={preview.quantity === 0} onClick={() => onQuantityChange(String(preview.quantity - 1))}>−</button>
          <label className="quantity-input">
            <span className="sr-only">거래 수량</span>
            <input
              type="text"
              inputMode="numeric"
              pattern="[0-9]*"
              autoComplete="off"
              value={quantityInput}
              disabled={noAvailableQuantity}
              aria-describedby="quantity-help"
              onChange={(event) => onQuantityChange(event.target.value)}
              onBlur={() => { if (quantityInput === '') onQuantityChange('0') }}
            />
            <span>주</span>
          </label>
          <button type="button" aria-label="거래 수량 늘리기" disabled={preview.quantity >= preview.availableQuantity} onClick={() => onQuantityChange(String(preview.quantity + 1))}>+</button>
        </div>
        <div className="quantity-presets" role="group" aria-label="거래 수량 비율">
          {[{ label: '25%', ratio: 0.25 }, { label: '50%', ratio: 0.5 }, { label: '최대', ratio: 1 }].map((preset) => (
            <button className="filter-button" type="button" disabled={noAvailableQuantity} onClick={() => onQuantityChange(String(Math.floor(preview.availableQuantity * preset.ratio)))} key={preset.label}>{preset.label}</button>
          ))}
        </div>
        <span className="available-quantity" id="quantity-help">{tradeLabel} 가능 <strong>{formatNumber(preview.availableQuantity)}주</strong></span>
      </div>
      <dl className="trade-summary">
        <div><dt>종목 단가</dt><dd>{formatWon(asset.price)}</dd></div>
        <div><dt>예상 거래 금액 <span>· {formatNumber(preview.quantity)}주</span></dt><dd>{formatWon(preview.estimatedAmount)}</dd></div>
        <div><dt>거래 후 예상 현금</dt><dd>{formatWon(preview.cashAfterTrade)}</dd></div>
      </dl>
      <button className={`trade-confirm-button ${!isBuy ? 'is-sell' : ''}`} type="button" disabled><strong>{isBuy ? 'BUY' : 'SELL'}</strong><span>{asset.name} {formatNumber(preview.quantity)}주 {tradeLabel}</span><PixelIcon name="arrow" /></button>
      <p className="trade-note"><span className="status-dot" />{noAvailableQuantity ? (isBuy ? '매수 가능한 현금이 부족합니다.' : '보유 종목이 없어 매도할 수 없습니다.') : '수량과 금액만 미리 보며, 실제 거래는 실행되지 않습니다.'}</p>
    </section>
  )
}
