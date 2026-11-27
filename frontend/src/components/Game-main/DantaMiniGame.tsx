import { useEffect, useMemo, useRef, useState } from 'react'
import type { DantaSession, GameAsset, GameState, TradeSide } from '../../types/game'
import { cancelDanta, finishDanta, startDanta, tradeDanta } from '../../services/games'
import { formatNumber, formatSignedWon, formatWon } from './formatters'
import './DantaMiniGame.css'

interface Props {
  gameId: string
  asset: GameAsset
  game: GameState
  onGameUpdate: (game: GameState) => void
  onClose: () => void
}

const DURATION_MS = 60_000

export default function DantaMiniGame({ gameId, asset, game, onGameUpdate, onClose }: Props) {
  const session = game.dantaSession as DantaSession | null | undefined
  const [budget, setBudget] = useState('')
  const [quantity, setQuantity] = useState('1')
  const [prices, setPrices] = useState<number[]>([asset.price])
  const [remainingMs, setRemainingMs] = useState(DURATION_MS)
  const [startedAt, setStartedAt] = useState<number | null>(null)
  const [countdown, setCountdown] = useState<number | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [result, setResult] = useState<{ profit: number; amount: number } | null>(null)
  const ending = useRef(false)
  const [settlementPrice, setSettlementPrice] = useState<number | null>(null)
  const settling = useRef(false)
  const pendingTrade = useRef<Promise<void> | null>(null)
  const price = prices.at(-1) ?? asset.price
  const latestPrice = useRef(price)
  latestPrice.current = price
  const latestSession = useRef(session)
  latestSession.current = session
  const latestGame = useRef(game)
  latestGame.current = game
  const maxBudget = game.cash
  const setupQuantity = Number(quantity)
  const setupTradeAmount = asset.price * setupQuantity
  const validSetupQuantity = Number.isSafeInteger(setupQuantity) && setupQuantity > 0 && Number.isSafeInteger(setupTradeAmount)
  const totalAssetValue = session ? session.cash + session.shares * price : 0
  const profit = session ? totalAssetValue - session.initialCash : 0
  const chart = useMemo(() => {
    const width = 720, height = 250, pad = 22
    const low = Math.min(...prices), high = Math.max(...prices)
    const span = high - low || Math.max(1, high * 0.002)
    return prices.map((value, index) => ({
      x: pad + (prices.length <= 1 ? 0 : index / (prices.length - 1)) * (width - pad * 2),
      y: height - pad - ((value - low) / span) * (height - pad * 2),
    })).map(point => `${point.x},${point.y}`).join(' ')
  }, [prices])

  useEffect(() => {
    if (countdown === null) return
    const timer = window.setTimeout(() => {
      if (countdown === 1) {
        setCountdown(null)
        setStartedAt(Date.now())
      } else setCountdown(countdown - 1)
    }, 1000)
    return () => window.clearTimeout(timer)
  }, [countdown])

  useEffect(() => {
    if (startedAt === null || result || settlementPrice !== null) return
    let frame: number
    const updateTimer = () => {
      if (ending.current) return
      const nextRemaining = Math.max(0, DURATION_MS - (Date.now() - startedAt))
      setRemainingMs(nextRemaining)
      if (nextRemaining === 0 && !ending.current) {
        void finishAt(latestPrice.current)
      }
      if (nextRemaining > 0) frame = window.requestAnimationFrame(updateTimer)
    }
    frame = window.requestAnimationFrame(updateTimer)
    return () => window.cancelAnimationFrame(frame)
  // finishAt is stable for this active run; latest price is read from ref below.
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [startedAt, result, settlementPrice])

  useEffect(() => {
    if (startedAt === null || result || settlementPrice !== null) return
    const tick = window.setInterval(() => {
      if (ending.current) return
      setPrices(current => {
        const last = current.at(-1) ?? asset.price
        const noise = (Math.random() - 0.48) * 0.009
        const next = Math.max(1, Math.round(last * (1 + noise)))
        return [...current.slice(-139), next]
      })
    }, 500)
    return () => window.clearInterval(tick)
  }, [asset.price, startedAt, result, settlementPrice])

  async function begin() {
    const amount = Number(budget), unit = Number(quantity)
    if (!Number.isSafeInteger(amount) || amount <= 0 || amount > maxBudget) {
      setError('시작 자금은 보유 현금 이하의 양의 정수로 입력해 주세요.')
      return
    }
    if (!Number.isSafeInteger(unit) || unit <= 0) {
      setError('1회 거래 수량은 양의 정수로 입력해 주세요.')
      return
    }
    setBusy(true); setError('')
    try {
      const { game: updated } = await startDanta(gameId, asset.id, amount, unit)
      onGameUpdate(updated)
      setPrices([asset.price]); setRemainingMs(DURATION_MS); setCountdown(3)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : '단타를 시작하지 못했습니다.')
    } finally { setBusy(false) }
  }

  async function execute(side: TradeSide) {
    if (!latestSession.current || startedAt === null || busy || result || remainingMs === 0 || ending.current) return
    setBusy(true); setError('')
    const order = (async () => { try {
      const { game: updated } = await tradeDanta(gameId, side, price)
      latestSession.current = updated.dantaSession
      latestGame.current = updated
      onGameUpdate(updated)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : '주문을 처리하지 못했습니다.')
    } finally { if (!ending.current) setBusy(false) } })()
    pendingTrade.current = order
    await order
    pendingTrade.current = null
  }

  async function finishAt(lastPrice: number) {
    if (settling.current || result) return
    settling.current = true
    ending.current = true
    setSettlementPrice(lastPrice)
    setBusy(true); setError('')
    await pendingTrade.current
    const activeSession = latestSession.current
    if (!activeSession) { settling.current = false; setBusy(false); return }
    try {
      const { game: updated } = await finishDanta(gameId, lastPrice)
      const amount = updated.cash - latestGame.current.cash
      onGameUpdate(updated)
      setResult({ amount, profit: amount - activeSession.initialCash })
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : '단타 정산에 실패했습니다. 다시 시도해 주세요.')
    } finally { settling.current = false; setBusy(false) }
  }

  async function cancel() {
    setBusy(true); setError('')
    try {
      if (session) {
        const { game: updated } = await cancelDanta(gameId)
        onGameUpdate(updated)
      }
      onClose()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : '단타를 취소하지 못했습니다.')
    } finally { setBusy(false) }
  }

  const timeLabel = `${Math.floor(remainingMs / 1000).toString().padStart(2, '0')}:${Math.floor((remainingMs % 1000) / 10).toString().padStart(2, '0')}`
  const isUp = price >= asset.price

  return <section className="danta-screen game-panel" aria-label="단타 미니게임">
    <header className="danta-header">
      <div><span className="danta-kicker">GALAXY EXCHANGE / DAY TRADING</span><h2>{asset.name} <small>{asset.symbol}</small></h2></div>
      <div className="danta-header-meta"><span>이번 달 기회 <b>{game.dantaUsesMonth ?? 0}/2</b></span>
        {session && !result && startedAt !== null && <span className="danta-timer" role="timer" aria-label={`남은 시간 ${timeLabel}`}>{timeLabel}</span>}</div>
    </header>

    {!session && !result ? <div className="danta-setup">
      <div className="danta-setup-copy"><span>MINI GAME</span><h3>60초 단타에 도전하세요</h3>
        <div className="danta-setup-price"><span>선택 종목 현재가</span><strong>{formatWon(asset.price)}</strong></div>
        <p>기존 보유 주식과 분리된 단타 계좌로 거래합니다. 수수료와 슬리피지는 적용되지 않습니다.</p>
        <p>이번 달 남은 기회: <strong>{Math.max(0, 2 - (game.dantaUsesMonth ?? 0))}회</strong></p></div>
      <div className="danta-fields">
        <label>시작 자금 <span>보유 현금 {formatWon(maxBudget)}</span>
          <input type="number" min="1" max={maxBudget} step="1" value={budget} onChange={event => setBudget(event.target.value)} placeholder="사용할 금액" disabled={busy} /></label>
        <div className="danta-presets" role="group" aria-label="보유 현금 비율로 시작 자금 설정">
          {[25, 50, 75, 100].map(percent => {
            const amount = Math.floor(maxBudget * percent / 100)
            return <button key={percent} type="button" disabled={busy || amount <= 0} aria-pressed={budget !== '' && Number(budget) === amount}
              onClick={() => setBudget(String(amount))}>{percent}%</button>
          })}
        </div>
        <label>매수·매도 1회당 수량
          <input type="number" min="1" step="1" value={quantity} onChange={event => setQuantity(event.target.value)} disabled={busy} /></label>
        <div className="danta-presets" role="group" aria-label="1회 거래 수량 설정">
          {[1, 5, 10].map(unit => <button key={unit} type="button" disabled={busy} aria-pressed={Number(quantity) === unit}
            onClick={() => setQuantity(String(unit))}>{unit}주</button>)}
        </div>
        <div className="danta-trade-preview" aria-live="polite"><span>현재가 기준 1회 거래 금액</span>
          <strong>{validSetupQuantity ? `${formatNumber(setupQuantity)}주 × ${formatWon(asset.price)} = ${formatWon(setupTradeAmount)}` : '올바른 수량을 입력해 주세요.'}</strong>
          {validSetupQuantity && Number(budget) > 0 && setupTradeAmount > Number(budget) && <small>설정한 시작 자금으로는 현재가에 1회 매수할 수 없습니다.</small>}
        </div>
        <button className="danta-primary" type="button" disabled={busy || (game.dantaUsesMonth ?? 0) >= 2 || maxBudget <= 0} onClick={() => void begin()}>{busy ? '준비 중…' : '단타 시작'}</button>
        <button className="danta-secondary" type="button" onClick={onClose} disabled={busy}>돌아가기</button>
      </div>
    </div> : null}

    {session && !result && countdown !== null && <div className="danta-countdown" role="status" aria-live="assertive">잠시 후 시작합니다<strong>{countdown}</strong></div>}

    {session && !result && startedAt !== null ? <>
      <div className="danta-market-strip"><div><span>현재가</span><strong className={isUp ? 'up' : 'down'}>{formatWon(price)}</strong></div>
        <div><span>시작가 대비</span><strong className={isUp ? 'up' : 'down'}>{((price / asset.price - 1) * 100).toFixed(2)}%</strong></div>
        <div><span>단타 계좌 현금</span><strong>{formatWon(session.cash)}</strong></div>
        <div><span>단타 보유량</span><strong>{formatNumber(session.shares)}주</strong></div>
        <div><span>평가 손익</span><strong className={profit >= 0 ? 'up' : 'down'}>{formatSignedWon(profit)}</strong></div></div>
      <div className={`danta-chart ${isUp ? 'chart-up' : 'chart-down'}`}>
        <svg viewBox="0 0 720 250" role="img" aria-label={`${asset.name} 단타 실시간 가격 차트`}>
          {[30, 77, 124, 171, 218].map(y => <line key={y} x1="0" x2="720" y1={y} y2={y} />)}
          {prices.length > 1 && <polyline points={chart} />}
          <text x="12" y="20">{formatNumber(Math.max(...prices))}원</text>
          <text x="12" y="242">{formatNumber(Math.min(...prices))}원</text>
        </svg><div className="danta-chart-caption"><span>시작 {formatWon(asset.price)}</span><span>최근 60초 가격 흐름</span><span>{formatWon(price)}</span></div>
      </div>
      <div className="danta-order-row"><span>1회 주문 수량 <strong>{formatNumber(session.unitQuantity)}주</strong><small>현재가 기준 {formatWon(price * session.unitQuantity)}</small></span>
        <button type="button" className="danta-buy" disabled={busy || settlementPrice !== null || remainingMs === 0 || session.cash < price * session.unitQuantity} onClick={() => void execute('buy')}>매수 {formatNumber(session.unitQuantity)}주</button>
        <button type="button" className="danta-sell" disabled={busy || settlementPrice !== null || remainingMs === 0 || session.shares < session.unitQuantity} onClick={() => void execute('sell')}>매도 {formatNumber(session.unitQuantity)}주</button>
        {busy && <span className="danta-order-status" role="status">{settlementPrice !== null ? '정산 중…' : '주문 처리 중…'}</span>}
      </div>
    </> : null}

    {result && <div className="danta-result"><span>TRADING COMPLETE</span><h3>단타 정산 완료</h3>
      <p>최종 정산액 <strong>{formatWon(result.amount)}</strong></p><p>이번 단타 손익 <strong className={result.profit >= 0 ? 'up' : 'down'}>{formatSignedWon(result.profit)}</strong></p>
      <p className="danta-price-note">{asset.name}의 {game.currentMonth}월 종가가 {formatWon(price)}으로 반영되었습니다.</p>
      <button className="danta-primary" type="button" onClick={onClose}>종목 상세로 돌아가기</button></div>}
    {error && <p className="danta-error" role="alert">{error}</p>}
    {session && !result && <button className="danta-abort" type="button" disabled={busy}
      onClick={() => startedAt === null ? void cancel() : void finishAt(settlementPrice ?? latestPrice.current)}>
      {startedAt === null ? '시작 취소 · 시작 자금 반환' : settlementPrice !== null ? '현재가 정산 다시 시도' : '그만두기 · 현재가로 정산'}
    </button>}
  </section>
}
