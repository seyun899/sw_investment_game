import type { NewsEvent, NewsEventId } from '../../types/game'

interface Props {
  event: NewsEvent
  number: number
  discoveredMonth?: number
  selected: boolean
  finished: boolean
  onSelect: (eventId: NewsEventId) => void
  onPreview: (event: NewsEvent) => void
}

export default function NewsCard({ event, number, discoveredMonth, selected, finished, onSelect, onPreview }: Props) {
  const unlocked = discoveredMonth !== undefined
  const label = unlocked ? event.title : `${event.grade}등급 미확인 카드 ${String(number).padStart(2, '0')}`

  return (
    <article className={`news-card ${unlocked ? 'is-unlocked' : 'is-locked'} ${selected ? 'is-queued' : ''}`} data-grade={event.grade}>
      {unlocked ? (
        <button className="news-card-art" type="button" aria-label={`${event.title} 카드 크게 보기`} onClick={() => onPreview(event)}>
          <img src={event.image} alt={`${event.grade}등급 ${event.title} 이벤트 카드`} width="1024" height="1536" loading="lazy" />
          <span className="card-preview-label">카드 크게 보기 ↗</span>
        </button>
      ) : (
        <button className="news-card-back" type="button" aria-label={`${label} 선택`} aria-pressed={selected}
          disabled={finished} onClick={() => onSelect(event.id)}>
          <span className="card-back-top"><span className="event-grade">{event.grade}등급</span><span>No. {String(number).padStart(2, '0')}</span></span>
          <span className="card-back-center">
            <svg viewBox="0 0 40 48" className="card-lock" fill="currentColor" aria-hidden="true" shapeRendering="crispEdges">
              <path d="M12 2h16v4h4v4h4v12h4v24H0V22h4V10h4V6h4zm0 8v12h16V10zm4 20v8h8v-8z" fillRule="evenodd" />
            </svg>
            <strong>???</strong><span>아직 발견하지 못한 소식</span>
          </span>
          <span className="card-back-bottom">GALAXY NEWS ARCHIVE<br /><span>이벤트 발생 시 공개됩니다</span></span>
        </button>
      )}
      <div className="news-card-info">
        <div className="news-card-status"><span>{unlocked ? `${discoveredMonth}개월에 발견` : '미발견'}</span><span>{selected ? '발생 대기 중' : unlocked ? '공개 완료' : 'LOCKED'}</span></div>
        {unlocked && <><h3>{event.title}</h3><p className="sr-only">{event.description}</p>
          <ul className="sr-only" aria-label="영향 카테고리">{event.effects.map((effect) => <li key={effect.category}>{effect.category} {effect.rate > 0 ? '상승' : '하락'}</li>)}</ul></>}
        <button className={`event-select-button ${selected ? 'is-selected' : ''}`} type="button" disabled={finished}
          aria-label={`${label} ${selected ? '선택 취소' : '다음 달 이벤트로 선택'}`} aria-pressed={selected} onClick={() => onSelect(event.id)}>
          {finished ? '이번 게임 종료' : selected ? '선택됨 · 선택 취소' : '다음 달 이벤트로 선택'}
        </button>
      </div>
    </article>
  )
}
