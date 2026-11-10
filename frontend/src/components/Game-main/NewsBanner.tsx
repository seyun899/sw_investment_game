import type { MarketEvent } from '../../types/game'
import PixelIcon from './PixelIcon'

export default function NewsBanner({ event }: { event: MarketEvent }) {
  return (
    <aside className="news-banner" aria-label="이번 달 주요 시장 이벤트" aria-live="polite">
      <div className="news-label"><PixelIcon name="meteor" /><strong>BREAKING</strong></div>
      <p><strong>{event.title}</strong><span className="news-separator">·</span>{event.description}</p>
      <span className="event-countdown">{event.countdown}</span>
    </aside>
  )
}
