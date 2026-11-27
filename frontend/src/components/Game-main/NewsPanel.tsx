import { useRef, useState } from 'react'
import { newsEvents } from '../../data/newsEvents'
import type { GameState, NewsEvent } from '../../types/game'
import EventCardDialog from './EventCardDialog'
import NewsCard from './NewsCard'
import TriggerNewsArchive from './TriggerNewsArchive'

export default function NewsPanel({ game }: { game: GameState }) {
  const [grade, setGrade] = useState<'all' | 1 | 2 | 3>('all')
  const [preview, setPreview] = useState<NewsEvent | null>(null)
  const dialog = useRef<HTMLDialogElement>(null)
  const discovered = Object.keys(game.discoveredEvents).length

  function previewCard(event: NewsEvent) {
    setPreview(event)
    dialog.current?.showModal()
  }

  return (
    <>
    <TriggerNewsArchive game={game} />
    {game.eventChain.surpriseHistory.length > 0 && <section className="trigger-news-panel game-panel" aria-labelledby="surprise-history-heading">
      <div className="section-heading"><div><span className="section-eyebrow">SURPRISE EVENT LOG</span><h2 id="surprise-history-heading">돌발 이벤트 기록</h2></div></div>
      <div className="trigger-news-list">{[...game.eventChain.surpriseHistory].reverse().map((event, index) => <details className="trigger-news-item" key={`${event.month}-${event.eventId}-${index}`}>
        <summary><span>{event.month}월 종료</span><strong>{event.title}</strong><small>적용된 효과 +</small></summary>
        <p>{event.description}</p>
        {Number(event.rateDelta) !== 0 && <p>{event.targetCategory ?? '전체'} {Number(event.rateDelta) > 0 ? '+' : ''}{Number((Number(event.rateDelta) * 100).toFixed(2))}%</p>}
        {event.cashDelta !== 0 && <p>현금 {event.cashDelta > 0 ? '+' : ''}{event.cashDelta.toLocaleString('ko-KR')}원</p>}
      </details>)}</div>
    </section>}
    <section className="archive-panel game-panel" aria-labelledby="news-heading">
      <div className="section-heading"><div><span className="section-eyebrow">MARKET EVENT ARCHIVE</span><h2 id="news-heading">시장 이벤트 도감</h2>
        <p>시장의 가격 변동 이벤트와 기존 카드 기록을 확인하세요.</p></div>
        <div className="collection-count"><strong>{discovered}<span> / {newsEvents.length}</span></strong><span>발견한 이벤트</span></div>
      </div>
      <div className="archive-guide"><span className="status-dot" /><p><strong>다음 달 진행</strong>을 누르면 그달의 시장 이벤트가 공개됩니다. 발견한 카드를 누르면 내용을 다시 볼 수 있습니다.</p></div>
      <div className="news-toolbar"><div className="grade-filters" role="group" aria-label="이벤트 등급">
        {(['all', 1, 2, 3] as const).map((value) => <button type="button" className={`filter-button ${grade === value ? 'is-active' : ''}`}
          aria-pressed={grade === value} key={value} onClick={() => setGrade(value)}>{value === 'all' ? '전체' : `${value}등급`} <span>{newsEvents.filter((event) => value === 'all' || event.grade === value).length}</span></button>)}
      </div></div>
      <div className="news-card-grid">
        {newsEvents.map((event, index) => ({ event, number: index + 1 })).filter(({ event }) => grade === 'all' || event.grade === grade).map(({ event, number }) => (
          <NewsCard key={event.id} event={event} number={number} discoveredMonth={game.discoveredEvents[event.id]}
            onPreview={previewCard} />
        ))}
      </div>
      <EventCardDialog dialogRef={dialog} event={preview} />
    </section>
    </>
  )
}
