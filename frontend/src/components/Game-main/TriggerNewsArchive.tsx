import { useState } from 'react'
import type { GameState } from '../../types/game'
import PixelIcon from './PixelIcon'
import SignalNewsCard from './SignalNewsCard'
import { getNewsRelations } from '../../utils/eventChain'
import type { ChainSelection } from '../../pages/Game-main/gameUi'

export default function TriggerNewsArchive({ game, onOpenConnections }: { game: GameState; onOpenConnections?: (selection: ChainSelection | null) => void }) {
  const [order, setOrder] = useState<'latest' | 'first'>('latest')
  const found = game.eventChain.news.filter(news => news.discoveredMonth !== null)
    .sort((a, b) => order === 'latest' ? b.discoveredMonth! - a.discoveredMonth! : a.discoveredMonth! - b.discoveredMonth!)
  const latestMonth = Math.max(0, ...found.map(news => news.discoveredMonth!))
  return <section className="trigger-news-panel news-feed-panel game-panel" aria-labelledby="trigger-news-heading">
    <div className="section-heading news-feed-heading"><div><span className="section-eyebrow">GALAXY NEWS FEED</span><h2 id="trigger-news-heading">뉴스</h2>
      <p>은하 곳곳에서 도착한 소식들. 연결된 소식이 모이면 특수 이벤트가 시작됩니다.</p></div>
      <div className="collection-count"><strong>{found.length}<span> / {game.eventChain.news.length}</span></strong><span>발견한 소식</span></div>
    </div>
    <div className="news-toolbar"><div className="grade-filters" role="group" aria-label="뉴스 정렬">
      {(['latest', 'first'] as const).map(value => <button key={value} type="button" className={`filter-button ${order === value ? 'is-active' : ''}`}
        aria-pressed={order === value} onClick={() => setOrder(value)}>{value === 'latest' ? '최근 발견순' : '처음 발견순'}</button>)}
    </div>{onOpenConnections && <button className="news-connections-button" type="button" onClick={() => onOpenConnections(null)}>뉴스 관계도 전체 보기 <span aria-hidden="true">↗</span></button>}</div>
    {found.length === 0 ? <div className="news-feed-empty"><PixelIcon name="news" /><h3>아직 도착한 소식이 없습니다</h3>
      <p>첫 턴을 마치면 뉴스가 공개됩니다.<br />발견한 소식은 이곳에서 다시 읽을 수 있습니다.</p></div>
      : <div className="signal-news-grid">{found.map(news => <SignalNewsCard key={news.id} news={news}
        number={game.eventChain.news.findIndex(item => item.id === news.id) + 1}
        connections={getNewsRelations(game, news.id)} latest={news.discoveredMonth === latestMonth}
        onOpenNews={onOpenConnections ? () => onOpenConnections({ kind: 'news', id: news.id }) : undefined}
        onOpenEvent={onOpenConnections ? id => onOpenConnections({ kind: 'event', id }) : undefined} />)}</div>}
  </section>
}
