import { useRef, useState } from 'react'
import { newsEvents } from '../../data/newsEvents'
import type { GameState, NewsEvent, NewsEventId } from '../../types/game'
import EventCardDialog from './EventCardDialog'
import NewsCard from './NewsCard'

export default function NewsPanel({ game, onSelectEvent }: { game: GameState; onSelectEvent: (eventId: NewsEventId) => void }) {
  const [grade, setGrade] = useState<'all' | 1 | 2 | 3>('all')
  const [preview, setPreview] = useState<NewsEvent | null>(null)
  const dialog = useRef<HTMLDialogElement>(null)
  const discovered = Object.keys(game.discoveredEvents).length
  const pending = newsEvents.find((event) => event.id === game.pendingEventId)
  const pendingNumber = newsEvents.findIndex((event) => event.id === game.pendingEventId) + 1

  function previewCard(event: NewsEvent) {
    setPreview(event)
    dialog.current?.showModal()
  }

  return (
    <section className="archive-panel game-panel" aria-labelledby="news-heading">
      <div className="section-heading"><div><span className="section-eyebrow">GALAXY NEWS ARCHIVE</span><h2 id="news-heading">뉴스 도감</h2>
        <p>미지의 소식을 발견하고, 시장의 변화를 읽어보세요.</p></div>
        <div className="collection-count"><strong>{discovered}<span> / {newsEvents.length}</span></strong><span>발견한 이벤트</span></div>
      </div>
      <div className="archive-guide"><span className="status-dot" /><p>??? 카드를 선택한 뒤 <strong>다음 달 진행</strong>을 누르면 해당 이벤트가 발생하고 카드가 공개됩니다. 선택하지 않으면 이벤트가 자동으로 발생합니다.</p></div>
      <div className="news-toolbar"><div className="grade-filters" role="group" aria-label="이벤트 등급">
        {(['all', 1, 2, 3] as const).map((value) => <button type="button" className={`filter-button ${grade === value ? 'is-active' : ''}`}
          aria-pressed={grade === value} key={value} onClick={() => setGrade(value)}>{value === 'all' ? '전체' : `${value}등급`} <span>{newsEvents.filter((event) => value === 'all' || event.grade === value).length}</span></button>)}
      </div><p className="event-queue" role="status">{pending ? <>다음 달: <strong>{game.discoveredEvents[pending.id] !== undefined ? pending.title : `${pending.grade}등급 ??? 카드 ${String(pendingNumber).padStart(2, '0')}`}</strong></> : game.currentMonth >= game.totalMonths ? '12개월 진행 완료' : '다음 달: 자동 이벤트'}</p></div>
      <div className="news-card-grid">
        {newsEvents.map((event, index) => ({ event, number: index + 1 })).filter(({ event }) => grade === 'all' || event.grade === grade).map(({ event, number }) => (
          <NewsCard key={event.id} event={event} number={number} discoveredMonth={game.discoveredEvents[event.id]}
            selected={game.pendingEventId === event.id} finished={game.currentMonth >= game.totalMonths} onSelect={onSelectEvent} onPreview={previewCard} />
        ))}
      </div>
      <EventCardDialog dialogRef={dialog} event={preview} />
    </section>
  )
}
