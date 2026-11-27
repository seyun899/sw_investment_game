import { useState } from 'react'
import type { GameState } from '../../types/game'

export default function TriggerNewsArchive({ game }: { game: GameState }) {
  const [order, setOrder] = useState<'latest' | 'first'>('latest')
  const found = game.eventChain.news.filter(news => news.discoveredMonth !== null)
    .sort((a, b) => order === 'latest' ? b.discoveredMonth! - a.discoveredMonth! : a.discoveredMonth! - b.discoveredMonth!)
  return <section className="trigger-news-panel game-panel" aria-labelledby="trigger-news-heading">
    <div className="section-heading"><div><span className="section-eyebrow">GALAXY NEWS FEED</span><h2 id="trigger-news-heading">발견한 뉴스</h2>
      <p>턴 종료마다 도착하는 소식입니다. 특수 이벤트 탭에서 소식의 연결을 확인하세요.</p></div>
      <div className="collection-count"><strong>{found.length}<span> / {game.eventChain.news.length}</span></strong><span>발견한 소식</span></div>
    </div>
    <div className="news-toolbar"><div className="grade-filters" role="group" aria-label="뉴스 정렬">
      {(['latest', 'first'] as const).map(value => <button key={value} type="button" className={`filter-button ${order === value ? 'is-active' : ''}`}
        aria-pressed={order === value} onClick={() => setOrder(value)}>{value === 'latest' ? '최근 발견순' : '처음 발견순'}</button>)}
    </div><span className="chain-hint">발견 기록은 게임이 끝날 때까지 유지됩니다.</span></div>
    {found.length === 0 ? <p className="chain-empty">아직 도착한 소식이 없습니다. 첫 턴을 마치면 뉴스가 공개됩니다.</p>
      : <div className="trigger-news-list">{found.map(news => <details key={news.id} className="trigger-news-item">
        <summary><span>{String(news.discoveredMonth).padStart(2, '0')}월</span><strong>{news.title}</strong><small>자세히 보기 +</small></summary>
        <p>{news.description}</p>
      </details>)}</div>}
  </section>
}
