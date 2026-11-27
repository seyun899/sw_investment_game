import type { TriggerNews } from '../../types/game'
import PixelIcon from './PixelIcon'

interface Props {
  news: TriggerNews
  number: number
  connections: number
  latest: boolean
}

export default function SignalNewsCard({ news, number, connections, latest }: Props) {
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
      <span>{connections > 0 ? `특수 이벤트 ${connections}개와 연결` : '발견한 소식'}
        <small>이 소식은 계속 보관됩니다</small></span>
    </div>
  </article>
}
