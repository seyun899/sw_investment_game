import type { NewsEvent } from '../../types/game'

interface Props {
  event: NewsEvent
  number: number
  discoveredMonth?: number
  onPreview: (event: NewsEvent) => void
}

export default function NewsCard({ event, number, discoveredMonth, onPreview }: Props) {
  const unlocked = discoveredMonth !== undefined

  return (
    <article className={`news-card ${unlocked ? 'is-unlocked' : 'is-locked'}`} data-grade={event.grade}>
      {unlocked ? (
        <button className="news-card-art" type="button" aria-label={`${event.title} 카드 크게 보기`} onClick={() => onPreview(event)}>
          {event.image ? <img src={event.image} alt={`${event.grade}등급 ${event.title} 이벤트 카드`} width="1024" height="1536" loading="lazy" /> : <strong>{event.title}</strong>}
          <span className="card-preview-label">카드 크게 보기 ↗</span>
        </button>
      ) : (
        <div className="news-card-back">
          <span className="card-back-top"><span className="event-grade">{event.grade}등급</span><span>No. {String(number).padStart(2, '0')}</span></span>
          <span className="card-back-center">
            <svg viewBox="0 0 40 48" className="card-lock" fill="currentColor" aria-hidden="true" shapeRendering="crispEdges">
              <path d="M12 2h16v4h4v4h4v12h4v24H0V22h4V10h4V6h4zm0 8v12h16V10zm4 20v8h8v-8z" fillRule="evenodd" />
            </svg>
            <strong>???</strong><span>아직 선택하지 않은 이벤트</span>
          </span>
          <span className="card-back-bottom">GALAXY EVENT ARCHIVE<br /><span>일반 이벤트 선택 시 공개됩니다</span></span>
        </div>
      )}
      <div className="news-card-info">
        {event.questEvent && <span className="quest-augment-label">퀘스트</span>}
        <div className="news-card-status"><span>{unlocked ? `${discoveredMonth}월에 기록` : '미기록'}</span><span>{unlocked ? '공개 완료' : 'LOCKED'}</span></div>
        {unlocked && <><h3>{event.title}</h3><p className="sr-only">{event.description}</p>
          <ul className="sr-only" aria-label="영향 카테고리">{event.effects.map((effect) => <li key={effect.category}>{effect.category} {effect.rate > 0 ? '상승' : '하락'}</li>)}</ul></>}
      </div>
    </article>
  )
}
