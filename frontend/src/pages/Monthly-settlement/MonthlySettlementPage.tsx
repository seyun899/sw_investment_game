import { useEffect, useRef } from 'react'
import type { MonthlySettlementReport } from '../../types/game'
import { formatNumber, formatSignedWon, formatWon } from '../../components/Game-main/formatters'
import './MonthlySettlementPage.css'

interface Props {
  report: MonthlySettlementReport
  finished: boolean
  busy: boolean
  error: string
  onConfirm: () => void
}

function signClass(amount: number) { return amount > 0 ? 'settlement-up' : amount < 0 ? 'settlement-down' : '' }

export default function MonthlySettlementPage({ report, finished, busy, error, onConfirm }: Props) {
  const title = useRef<HTMLHeadingElement>(null)
  useEffect(() => {
    title.current?.focus({ preventScroll: true })
    window.scrollTo({ top: 0, left: 0 })
  }, [])

  return <div className="game-main-page settlement-page" data-result={report.totalChange > 0 ? 'gain' : report.totalChange < 0 ? 'loss' : 'flat'}>
    <svg className="settlement-background-chart" viewBox="0 0 1200 640" preserveAspectRatio="none" aria-hidden="true" focusable="false">
      <polyline points="0,520 100,480 190,510 310,390 410,420 530,270 620,310 730,220 820,250 930,120 1040,170 1200,40" />
    </svg>
    <div className="settlement-brand"><span>✦ GALAXY EXCHANGE</span><span>갤럭시 증권거래소</span></div>
    <main className="monthly-settlement" aria-labelledby="settlement-title"
    aria-describedby="settlement-period">
    <div className="settlement-ticket"><span>MONTHLY ASSET REPORT</span><span>SEASON 01 <b>{String(report.fromMonth).padStart(2, '0')} → {String(report.toMonth).padStart(2, '0')}</b></span></div>
    <header className="settlement-header">
      <div><span className="settlement-kicker">GALAXY EXCHANGE / MONTHLY REPORT</span><h1 ref={title} tabIndex={-1} id="settlement-title">{report.fromMonth}월 투자 정산</h1></div>
      <div className="settlement-header-status">
        <div className="settlement-stamp" aria-label="정산 완료"><span>GALAXY EXCHANGE</span><strong>정산 완료</strong><span>REPORT CLOSED</span></div>
        <span className="settlement-next">{finished ? '최종 정산' : '다음 거래월'}<strong>{report.toMonth}월</strong></span>
      </div>
    </header>
    <p id="settlement-period" className="settlement-period">{report.fromMonth}월 → {report.toMonth}월 · 지난 정산 이후 전체 결과</p>
    {report.partial && <p className="settlement-legacy" role="note">기존 게임은 정산 기록을 시작한 시점부터 비교합니다. 이전 단타·현금 내역은 포함되지 않습니다.</p>}
    <div className="settlement-overview"><section className="settlement-summary" aria-label="월간 총자산 변화">
      <span>이번 달 최종 총자산</span><strong>{formatWon(report.totalAssets)}</strong>
      <div className={signClass(report.totalChange)}>{report.totalChange >= 0 ? '▲' : '▼'} {formatSignedWon(report.totalChange)} <b>{report.changeRate > 0 ? '+' : ''}{report.changeRate.toFixed(2)}%</b></div>
      <p>지난 정산 {formatWon(report.previousTotalAssets)} → 이번 정산 {formatWon(report.totalAssets)}</p>
    </section>
    <div className="settlement-balances">
      <div><span>현금</span><strong>{formatWon(report.cash)}</strong><small>지난 정산 대비 <b className={signClass(report.cash - report.previousCash)}>{formatSignedWon(report.cash - report.previousCash)}</b></small></div>
      <div><span>보유 주식 평가액</span><strong>{formatWon(report.holdingsValue)}</strong><small>지난 정산 대비 <b className={signClass(report.holdingsValue - report.previousHoldingsValue)}>{formatSignedWon(report.holdingsValue - report.previousHoldingsValue)}</b></small></div>
    </div>
    </div>
    <div className="settlement-body">
    <section aria-labelledby="settlement-positions-title">
      <div className="settlement-section-heading"><h3 id="settlement-positions-title">보유 종목 변화</h3><span className="settlement-position-count">총 {formatNumber(report.positions.length)}종목</span></div>
      <p className="settlement-positions-caption">신규 매수·전량 매도 포함</p>
      {report.positions.length === 0 ? <p className="settlement-empty">이번 기간에 보유하거나 거래한 종목이 없습니다.</p> : <>
        <div className="settlement-position-list" role="region" aria-labelledby="settlement-positions-title" aria-describedby="settlement-position-note" tabIndex={0}>
        <div className="settlement-table-heading"><span>종목 / 이전 → 현재 수량</span><span>이전가 → 현재가</span><span>평가액 증감</span></div>
        {report.positions.map(item => {
          const priceChange = item.price - item.previousPrice
          const previousValue = item.previousPrice * item.quantity
          const currentValue = item.price * item.quantity
          const valuationChange = priceChange * item.quantity
          return <div className="settlement-stock" key={item.assetId}>
          <div><strong>{item.name}</strong><span>{item.category} · {formatNumber(item.previousQuantity)} → {formatNumber(item.quantity)}주</span>
            <small>{item.previousQuantity === 0 && item.quantity > 0 ? '신규 보유' : item.previousQuantity > 0 && item.quantity === 0 ? '전량 매도' : item.previousQuantity === 0 && item.quantity === 0 ? '기간 내 매수·매도' : ''}</small></div>
          <div><span>{formatWon(item.previousPrice)} <span className={signClass(priceChange)}>→</span></span><strong className={signClass(priceChange)}>{formatWon(item.price)}</strong></div>
          <div><strong className={signClass(valuationChange)}>{formatSignedWon(valuationChange)}</strong><span>{formatWon(previousValue)} → {formatWon(currentValue)}</span></div>
        </div>})}
        </div>
        <p id="settlement-position-note" className="settlement-footnote">현재 보유 수량을 기준으로 가격 변동에 따른 평가액 변화만 표시합니다. 종목이 많으면 목록 안에서 스크롤해 확인하세요.</p>
      </>}
    </section>
    <section className="settlement-profit" aria-labelledby="settlement-profit-title">
      <div className="settlement-section-heading"><div><span className="settlement-kicker">PROFIT BREAKDOWN</span><h3 id="settlement-profit-title">월간 손익 구성</h3></div><span>항목을 눌러 상세 보기</span></div>
      <div className="settlement-ledger">
        <details><summary><span className="settlement-profit-icon" aria-hidden="true">↗</span><span><strong>주식 투자 손익</strong><small>실현손익 + 평가손익 변화</small></span><span className="settlement-amount"><b className={signClass(report.stockProfit)}>{formatSignedWon(report.stockProfit)}</b><small>내역 보기</small></span></summary>
          <div className="settlement-profit-details"><p><span>일반 매매 실현손익</span><b>{formatSignedWon(report.realizedProfit)}</b></p><p><span>보유 주식 평가손익 변화</span><b>{formatSignedWon(report.unrealizedChange)}</b></p></div></details>
        <details><summary><span className="settlement-profit-icon" aria-hidden="true">⚡</span><span><strong>단타 미니게임 손익</strong><small>정산 완료된 단타 {report.dantaResults.length}회 합계</small></span><span className="settlement-amount"><b className={signClass(report.dantaProfit)}>{formatSignedWon(report.dantaProfit)}</b><small>내역 보기</small></span></summary>
          <div className="settlement-profit-details">{report.dantaResults.length === 0 ? <p>완료된 단타가 없습니다.</p> : report.dantaResults.map((item, index) => <p key={index}><span>{index + 1}회차 · {item.name}</span><b className={signClass(item.profit)}>{formatSignedWon(item.profit)}</b></p>)}<small>투입한 시작 자금을 제외한 순손익입니다.</small></div></details>
        <details><summary><span className="settlement-profit-icon" aria-hidden="true">₩</span><span><strong>이벤트·증강 현금 증감</strong><small>현금 지급 및 차감 합계</small></span><span className="settlement-amount"><b className={signClass(report.cashChange)}>{formatSignedWon(report.cashChange)}</b><small>내역 보기</small></span></summary>
          <div className="settlement-profit-details">{report.cashEntries.length === 0 ? <p>현금 지급·차감 내역이 없습니다.</p> : report.cashEntries.map((item, index) => <p key={index}><span>{item.title}</span><b className={signClass(item.amount)}>{formatSignedWon(item.amount)}</b></p>)}</div></details>
        <div className="settlement-net"><div><strong>이번 달 순자산 {report.totalChange >= 0 ? '증가' : '감소'}</strong><small>위 세 항목의 합계</small></div><b>{formatSignedWon(report.totalChange)}</b></div>
      </div>
      <p className="settlement-footnote">뉴스·증강의 주가 효과는 주식 투자 손익에 포함됩니다.</p>
    </section>
    </div>
    <footer className="settlement-footer">
      <div className="settlement-receipt"><span className="settlement-barcode" aria-hidden="true" /><span>GX / MONTH {String(report.fromMonth).padStart(2, '0')} / REPORT CLOSED</span></div>
      {error && <p className="settlement-error" role="alert">{error}</p>}
      <button type="button" disabled={busy} onClick={onConfirm}>{busy ? '정산 확인 중…' : finished ? '확인 · 게임 종료 결과 보기' : `확인 · ${report.toMonth}월 거래 시작 →`}</button>
    </footer>
  </main>
    <div className="settlement-page-footer"><span>GALAXY EXCHANGE</span><span>가상 자산으로 즐기는 우주 투자 전략</span></div>
  </div>
}
