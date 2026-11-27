import type { TriggerNews } from '../../types/game'
import PixelIcon from './PixelIcon'
import type { getNewsRelations } from '../../utils/eventChain'

interface Props {
  news: TriggerNews
  number: number
  connections: ReturnType<typeof getNewsRelations>
  latest: boolean
  onOpenNews?: () => void
  onOpenEvent?: (id: string) => void
}

export default function SignalNewsCard({ news, number, connections, latest, onOpenNews, onOpenEvent }: Props) {
  return <article className={`signal-news-card ${latest ? 'is-latest' : ''}`} aria-labelledby={`news-title-${news.id}`}>
    <div className="signal-card-top">
      <span className="signal-card-number">NEWS / {String(number).padStart(2, '0')}</span>
      <span className="signal-card-month">{String(news.discoveredMonth).padStart(2, '0')}<span>월 발견</span></span>
    </div>
    <div className="signal-card-emblem" aria-hidden="true"><span /><PixelIcon name="news" /><span /></div>
    <div className="signal-card-content">
      <span className="signal-card-kicker">{latest ? '최근 도착한 소식' : '은하 뉴스 기록'}</span>
      <h3 id={`news-title-${news.id}`}>{news.title}</h3>
      <p>{news.description}</p>
    </div>
    <div className="signal-card-footer"><PixelIcon name="sparkle" />
      <span>{connections.length > 0 ? `특수 이벤트 ${connections.length}개와 연결` : '발견한 소식'}
        <small>{connections.length > 1 ? '모든 연결 사건의 조건에 함께 반영됩니다' : '이 소식은 계속 보관됩니다'}</small></span>
    </div>
    {connections.length > 0 && <ul className="signal-card-relations" aria-label="연결된 특수 이벤트">
      {connections.map(({ chain, label }) => <li key={chain.id} data-complete={Boolean(chain.occurrence)}>
        <button type="button" className="signal-relation-button" disabled={!onOpenEvent} onClick={() => onOpenEvent?.(chain.id)}>
          <span><strong>{label}</strong><small>{chain.occurrence ? `${chain.occurrence.month}월 발생 완료` : `뉴스 조건 ${chain.discoveredCount}/${chain.requiredNewsIds.length}`}</small></span>
          <span className="signal-relation-status">{chain.occurrence ? '완료' : `${chain.discoveredCount}/${chain.requiredNewsIds.length}`}</span>
        </button>
      </li>)}
    </ul>}
    {onOpenNews && <button type="button" className="signal-card-open" aria-label={`${news.title} 뉴스 관계도에서 보기`} onClick={onOpenNews}>
      뉴스 관계도에서 보기 <span aria-hidden="true">↗</span>
    </button>}
  </article>
}
