import { useRef, useState } from 'react'
import { eventCards as newsEvents } from '../../data/eventCards'
import type { GameState, NewsEvent } from '../../types/game'
import EventCardDialog from './EventCardDialog'
import NewsCard from './NewsCard'
import PixelIcon from './PixelIcon'

export default function EventsPanel({ game }: { game: GameState }) {
  const [view, setView] = useState<'market' | 'surprise'>('market')
  const [grade, setGrade] = useState<'all' | 1 | 2 | 3>('all')
  const [preview, setPreview] = useState<NewsEvent | null>(null)
  const dialog = useRef<HTMLDialogElement>(null)
  const discovered = Object.keys(game.discoveredEvents).length
  const surprises = [...game.eventChain.surpriseHistory].reverse()

  function previewCard(event: NewsEvent) {
    setPreview(event)
    dialog.current?.showModal()
  }

  return <section className="archive-panel game-panel" aria-labelledby="events-heading">
    <div className="section-heading"><div><span className="section-eyebrow">GALAXY EVENT ARCHIVE</span><h2 id="events-heading">이벤트</h2>
      <p>직접 선택한 일반 이벤트(증강)와 턴 종료 시 발생한 돌발 이벤트를 확인하세요.</p></div>
      <div className="collection-count"><strong>{discovered}<span> / {newsEvents.length}</span></strong><span>기록한 일반 이벤트</span></div>
    </div>
    <div className="event-view-filters" role="group" aria-label="이벤트 종류">
      <button type="button" className={`event-view-button ${view === 'market' ? 'is-active' : ''}`} aria-pressed={view === 'market'}
        onClick={() => setView('market')}><PixelIcon name="planet" />일반 이벤트 <span>{discovered}</span></button>
      <button type="button" className={`event-view-button ${view === 'surprise' ? 'is-active' : ''}`} aria-pressed={view === 'surprise'}
        onClick={() => setView('surprise')}><PixelIcon name="meteor" />돌발 이벤트 <span>{surprises.length}</span></button>
    </div>
    {view === 'market' ? <div aria-label="일반 이벤트 도감">
      <div className="archive-guide"><span className="status-dot" /><p>2월부터 턴 시작에 제시된 <strong>일반 이벤트 3개 중 하나를 선택</strong>합니다. 퀘스트를 완료하면 퀘스트 표시가 붙은 카드도 같은 선택지에 등장합니다. 선택한 카드의 효과는 그 턴 결산에 한 번 적용됩니다.</p></div>
      <div className="news-toolbar"><div className="grade-filters" role="group" aria-label="이벤트 등급">
        {(['all', 1, 2, 3] as const).map((value) => <button type="button" className={`filter-button ${grade === value ? 'is-active' : ''}`}
          aria-pressed={grade === value} key={value} onClick={() => setGrade(value)}>{value === 'all' ? '전체' : `${value}등급`} <span>{newsEvents.filter((event) => value === 'all' || event.grade === value).length}</span></button>)}
      </div></div>
      <div className="news-card-grid">
        {newsEvents.map((event, index) => ({ event, number: index + 1 })).filter(({ event }) => grade === 'all' || event.grade === grade).map(({ event, number }) => (
          <NewsCard key={event.id} event={event} number={number} discoveredMonth={game.discoveredEvents[event.id]} onPreview={previewCard} />
        ))}
      </div>
    </div> : <section className="surprise-archive" aria-labelledby="surprise-history-heading">
      <div className="surprise-archive-heading"><h3 id="surprise-history-heading">돌발 이벤트 기록</h3><p>최근에 발생한 순서로 표시됩니다.</p></div>
      {surprises.length === 0 ? <p className="chain-empty">아직 발생한 돌발 이벤트가 없습니다.</p>
        : <div className="surprise-event-grid">{surprises.map((event, index) => <article className="surprise-event-card" key={`${event.month}-${event.eventId}-${index}`}>
          <span className="surprise-event-month">{event.month}월 종료 · 돌발 이벤트</span><h4>{event.title}</h4><p>{event.description}</p>
          <ul className="surprise-event-effects" aria-label="적용된 효과">
            {Number(event.rateDelta) !== 0 && <li><span>{event.targetCategory ?? '전체'} 변동률</span>
              <strong className={Number(event.rateDelta) > 0 ? 'up' : 'down'}>{Number(event.rateDelta) > 0 ? '+' : ''}{Number((Number(event.rateDelta) * 100).toFixed(2))}%</strong></li>}
            {event.cashDelta !== 0 && <li><span>현금</span><strong className={event.cashDelta > 0 ? 'up' : 'down'}>{event.cashDelta > 0 ? '+' : ''}{event.cashDelta.toLocaleString('ko-KR')}원</strong></li>}
          </ul>
        </article>)}</div>}
    </section>}
    <EventCardDialog dialogRef={dialog} event={preview} />
  </section>
}
