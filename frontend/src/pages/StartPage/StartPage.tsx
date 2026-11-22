import { useState } from 'react'
import Leaderboard from '../../components/Leaderboard'
import './StartPage.css'

type StartPageProps = {
  onStart: () => void
  onResume?: () => void
  busy: 'create' | 'load' | null
  error: string
}

export default function StartPage({ onStart, onResume, busy, error }: StartPageProps) {
  const [showLeaderboard, setShowLeaderboard] = useState(false)

  return (
    <main className="start-page">
      <div className="start-stars" aria-hidden="true" />
      <svg className="start-chart" viewBox="0 0 1440 900" preserveAspectRatio="none" aria-hidden="true">
        <path className="chart-grid" d="M0 180H1440 M0 360H1440 M0 540H1440 M0 720H1440 M240 0V900 M480 0V900 M720 0V900 M960 0V900 M1200 0V900" />
        <path className="chart-line" d="M0 655 L90 620 L175 640 L260 520 L350 560 L440 445 L520 490 L610 390 L700 425 L785 300 L875 355 L960 260 L1050 315 L1140 190 L1230 245 L1320 130 L1400 165" />
      </svg>
      <div className="start-frame">
        <header className="start-topbar">
          <span className="start-mark"><span aria-hidden="true">✦</span> GALAXY EXCHANGE</span>
          <span className="start-season">SEASON 01 <i /> SIMULATION ONLINE</span>
        </header>

        <section className="start-hero" aria-labelledby="start-title">
          <div className="orbit-art" aria-hidden="true">
            <span className="planet"><i /></span><span className="orbit-satellite" />
            <span className="orbit-star star-a">✦</span><span className="orbit-star star-b">✧</span>
          </div>
          <div className="start-copy">
            <p className="start-eyebrow">VIRTUAL INVESTMENT SIMULATOR</p>
            <h1 id="start-title">GALAXY<br /><span>EXCHANGE</span></h1>
            <p className="start-description">나만의 전략으로 12개월의 우주 시장을 항해하세요.<br />기회는 별처럼 빛나고, 선택은 당신의 것입니다.</p>
            <div className="start-actions">
              <button className="start-primary" type="button" disabled={Boolean(busy)} onClick={onStart}>새 게임 시작 <span aria-hidden="true">↗</span></button>
              {onResume && <button className="start-secondary" type="button" disabled={Boolean(busy)} onClick={onResume}>이어하기</button>}
              <button className="start-secondary" type="button" onClick={() => setShowLeaderboard(true)}><span aria-hidden="true">▤</span> 리더보드</button>
            </div>
            {busy && <p role="status">{busy === 'create' ? '게임을 생성하는 중입니다.' : '게임을 불러오는 중입니다.'}</p>}
            {error && <p role="alert">{error}</p>}
            <div className="start-meta"><span><b>₩</b> 시작 자금 <strong>1,000만 원</strong></span><i /><span>12개월 시뮬레이션</span></div>
          </div>
        </section>

        <section className="start-guide" aria-label="게임 안내">
          <article><span className="guide-number">01</span><div><h2>기본 규칙</h2><p>초기 자금 1,000만 원으로 시작해 12개월 동안 투자하고, 마지막 달에 총자산과 수익률을 확인합니다.</p></div><span className="guide-icon" aria-hidden="true">◷</span></article>
          <article><span className="guide-number">02</span><div><h2>자산 거래</h2><p>다양한 가상 기업과 ETF를 살펴보고 매수·매도하세요. 매수는 보유 현금 안에서, 매도는 보유 수량만큼 가능합니다.</p></div><span className="guide-icon" aria-hidden="true">↗</span></article>
          <article><span className="guide-number">03</span><div><h2>돌발 이벤트</h2><p>매월 시장 뉴스와 자산 가격 변동이 공개됩니다. 이벤트 내용을 확인하고 다음 투자 전략을 세워보세요.</p></div><span className="guide-icon" aria-hidden="true">✦</span></article>
        </section>
        <footer className="start-footer"><span>GALAXY EXCHANGE <i /> INVESTMENT SIMULATOR</span><span>가상 자산으로 즐기는 투자 전략 게임</span></footer>
      </div>

      {showLeaderboard && <div className="leaderboard-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setShowLeaderboard(false) }}>
        <section className="leaderboard-dialog" role="dialog" aria-modal="true" aria-labelledby="leaderboard-title">
          <button className="dialog-close" type="button" aria-label="닫기" onClick={() => setShowLeaderboard(false)}>×</button>
          <span className="dialog-kicker">GALAXY EXCHANGE</span><h2 id="leaderboard-title">리더보드</h2>
          <Leaderboard />
          <button className="dialog-start" type="button" disabled={Boolean(busy)} onClick={() => { setShowLeaderboard(false); onStart() }}>게임 시작하기</button>
        </section>
      </div>}
    </main>
  )
}
