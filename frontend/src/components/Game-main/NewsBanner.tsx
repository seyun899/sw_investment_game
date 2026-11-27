import { useRef } from 'react'
import type { MarketEvent } from '../../types/game'
import EventCardDialog from './EventCardDialog'
import PixelIcon from './PixelIcon'

export default function NewsBanner({ event }: { event: MarketEvent }) {
  const dialog = useRef<HTMLDialogElement>(null)

  return (
    <aside className="news-banner" aria-label="이번 달 주요 시장 이벤트" aria-live="polite">
      <button className="news-banner-trigger" type="button" aria-haspopup="dialog" aria-label={`${event.title} 이벤트 카드 보기`}
        onClick={() => dialog.current?.showModal()}>
        <span className="news-label"><PixelIcon name="meteor" /><strong>BREAKING</strong></span>
        <span className="news-banner-copy"><strong>{event.title}</strong><span className="news-separator">·</span>{event.description}</span>
        <span className="event-countdown">{event.countdown}</span>
        <span className="event-open-hint">카드 보기 ↗</span>
      </button>
      <EventCardDialog dialogRef={dialog} event={event} />
    </aside>
  )
}
