import type { RefObject } from 'react'
import { eventCards as newsEvents } from '../../data/eventCards'
import type { MarketEvent, NewsEvent } from '../../types/game'
import PixelIcon from './PixelIcon'

interface Props {
  dialogRef: RefObject<HTMLDialogElement | null>
  event: MarketEvent | NewsEvent | null
}

export default function EventCardDialog({ dialogRef, event }: Props) {
  const card = event && ('image' in event ? event : newsEvents.find((item) => item.id === event.eventId))

  return (
    <dialog className="event-preview" ref={dialogRef} data-grade={card ? card.grade : 'intro'} aria-label={event ? `${event.title} 카드 상세` : '이벤트 카드 상세'}
      onClick={(click) => {
        if (click.target === click.currentTarget) click.currentTarget.close()
      }}>
      {event && <div className="augment-stage">
        <div className="augment-dialog-heading"><span>{card?.questEvent ? 'GALAXY QUEST EVENT' : 'GALAXY NORMAL EVENT'}</span><h2>{'countdown' in event ? `${event.countdown} · ${card?.questEvent ? '퀘스트 이벤트' : '일반 이벤트'}` : card?.questEvent ? '기록한 퀘스트 이벤트' : '기록한 일반 이벤트'}</h2></div>
        <article className="augment-event-card">
          <button className="augment-close" type="button" aria-label="이벤트 카드 닫기" onClick={() => dialogRef.current?.close()}>×</button>
          <div className="augment-tier"><span /><div className="augment-tier-symbol"><PixelIcon name={card ? 'sparkle' : 'planet'} /></div><span /></div>
          {card?.questEvent && <span className="quest-augment-label">퀘스트</span>}
          <span className="augment-grade">{card ? `${card.grade}등급 이벤트` : '은하 거래소에 오신 것을 환영합니다'}</span>
          <h3>{event.title}</h3>
          {card?.image && <div className="augment-event-art"><img src={card.image} alt={`${card.title} 일러스트`} width="1024" height="1536" /></div>}
          <p className="augment-description">{event.description}</p>
          {card ? <div className="augment-effects"><h4>영향 카테고리</h4><ul>
            {card.effects.map((effect) => <li key={effect.category} data-category={effect.category}>
              <span className="category-square" />{effect.category}<span className={effect.rate > 0 ? 'up' : 'down'} aria-label={effect.rate > 0 ? '상승' : '하락'}>{effect.rate > 0 ? '▲' : '▼'}</span>
            </li>)}
          </ul>{!!card.cashDelta && <p>참여 지원금 +{card.cashDelta.toLocaleString('ko-KR')}원 · 턴 결산 시 지급</p>}</div> : <p className="augment-intro-hint">다음 달을 진행하면 첫 이벤트가 발생합니다.</p>}
          <form method="dialog" className="augment-confirm"><button type="submit">확인</button></form>
        </article>
        <p className="augment-dismiss-hint">ESC 또는 바깥 영역을 눌러 닫기</p>
      </div>}
    </dialog>
  )
}
