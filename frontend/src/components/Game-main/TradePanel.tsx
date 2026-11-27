import type { GameAsset, TradeFeedback, TradeSide } from '../../types/game'
import type { TradeEstimate } from '../../utils/gameTransactions'
import { formatNumber, formatWon } from './formatters'
import PixelIcon from './PixelIcon'

interface TradePanelProps {
  busy?: boolean
  blocked?: string
  asset?: GameAsset
  preview: TradeEstimate
  side: TradeSide
  quantityInput: string
  quantityError: string | null
  feedback: TradeFeedback | null
  onSelectSide: (side: TradeSide) => void
  onQuantityChange: (value: string) => void
  onConfirm: () => void
}

export default function TradePanel({ busy = false, blocked, asset, preview, side, quantityInput, quantityError, feedback, onSelectSide, onQuantityChange, onConfirm }: TradePanelProps) {
  const isBuy = side === 'buy'
  const tradeLabel = isBuy ? '매수' : '매도'
  const noAvailableQuantity = preview.availableQuantity === 0
  const error = blocked ?? quantityError ?? preview.error

  return (
    <section className="trade-panel game-panel" aria-labelledby="trade-heading">
      <div className="panel-heading"><h2 id="trade-heading">TRADE</h2><span>현재가로 거래</span></div>
      <div className="trade-tabs" role="group" aria-label="거래 유형">
        <button type="button" className={`buy-tab ${isBuy ? 'is-active' : ''}`} aria-pressed={isBuy} onClick={() => onSelectSide('buy')}>매수</button>
        <button type="button" className={`sell-tab ${!isBuy ? 'is-active' : ''}`} aria-pressed={!isBuy} onClick={() => onSelectSide('sell')}>매도</button>
      </div>
      <div className="quantity-controls">
        <div className="quantity-stepper">
          <button type="button" aria-label="거래 수량 줄이기" disabled={!asset || preview.quantity === 0} onClick={() => onQuantityChange(String(preview.quantity - 1))}>−</button>
          <label className="quantity-input">
            <span className="sr-only">거래 수량</span>
            <input
              type="text"
              inputMode="numeric"
              pattern="[0-9]*"
              autoComplete="off"
              value={quantityInput}
              disabled={!asset}
              aria-invalid={Boolean(error)}
              aria-describedby="quantity-help trade-note"
              onChange={(event) => onQuantityChange(event.target.value)}
              onBlur={() => { if (quantityInput === '') onQuantityChange('0') }}
            />
            <span>주</span>
          </label>
          <button type="button" aria-label="거래 수량 늘리기" disabled={!asset || preview.quantity >= Number.MAX_SAFE_INTEGER} onClick={() => onQuantityChange(String(preview.quantity + 1))}>+</button>
        </div>
        <div className="quantity-presets" role="group" aria-label="거래 수량 비율">
          {[{ label: '25%', ratio: 0.25 }, { label: '50%', ratio: 0.5 }, { label: '최대', ratio: 1 }].map((preset) => (
            <button className="filter-button" type="button" disabled={noAvailableQuantity} onClick={() => onQuantityChange(String(Math.floor(preview.availableQuantity * preset.ratio)))} key={preset.label}>{preset.label}</button>
          ))}
        </div>
        <span className="available-quantity" id="quantity-help">{tradeLabel} 가능 <strong>{formatNumber(preview.availableQuantity)}주</strong></span>
      </div>
      <dl className="trade-summary">
        <div><dt>종목 단가</dt><dd>{asset ? formatWon(asset.price) : '—'}</dd></div>
        <div><dt>예상 거래 금액 <span>· {formatNumber(preview.quantity)}주</span></dt><dd>{preview.estimatedAmount === null ? '계산 불가' : formatWon(preview.estimatedAmount)}</dd></div>
        <div><dt>거래 후 예상 현금</dt><dd>{error || preview.cashAfterTrade === null ? '거래 불가' : formatWon(preview.cashAfterTrade)}</dd></div>
      </dl>
      <button className={`trade-confirm-button ${!isBuy ? 'is-sell' : ''}`} type="button" disabled={busy || !asset || Boolean(error)} onClick={onConfirm}><strong>{isBuy ? 'BUY' : 'SELL'}</strong><span>{asset?.name ?? '종목 선택'} {formatNumber(preview.quantity)}주 {tradeLabel}</span><PixelIcon name="arrow" /></button>
      <p className={`trade-note ${error ? 'down' : ''}`} id="trade-note" aria-live="polite"><span className="status-dot" />{busy ? '주문 처리 중입니다.' : error ?? '종목과 수량을 확인한 후 거래 버튼을 눌러 주세요.'}</p>
      {!busy && feedback && <p className={`trade-feedback ${feedback.kind}`} role={feedback.kind === 'error' ? 'alert' : 'status'}>{feedback.message}</p>}
    </section>
  )
}
