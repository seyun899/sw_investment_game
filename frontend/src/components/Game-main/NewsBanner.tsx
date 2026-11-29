import { useRef } from 'react'
import type { MarketEvent } from '../../types/game'
import EventCardDialog from './EventCardDialog'
import PixelIcon from './PixelIcon'
import { eventCards } from '../../data/eventCards'

export default function NewsBanner({ event }: { event: MarketEvent }) {
  const dialog = useRef<HTMLDialogElement>(null)
  const quest = eventCards.find(card => card.id === event.eventId)?.questEvent

  return (
    <aside className="news-banner" aria-label="선택한 일반 이벤트" aria-live="polite">
      <button className="news-banner-trigger" type="button" aria-haspopup="dialog" aria-label={`${event.title} 이벤트 카드 보기`}
        onClick={() => dialog.current?.showModal()}>
        <span className="news-label"><PixelIcon name="meteor" /><strong>{quest ? '퀘스트 이벤트' : '일반 이벤트'}</strong></span>
        <span className="news-banner-copy"><strong>{event.title}</strong><span className="news-separator">·</span>{event.description}</span>
        <span className="event-countdown">{event.countdown}</span>
        <span className="event-open-hint">카드 보기 ↗</span>
      </button>
      <EventCardDialog dialogRef={dialog} event={event} />
    </aside>
  )
}
