import type { GameState } from '../../types/game'
import type { ChainSelection, NewsView } from '../../pages/Game-main/gameUi'
import PixelIcon from './PixelIcon'
import TriggerNewsArchive from './TriggerNewsArchive'
import NewsConnectionsPanel from './NewsConnectionsPanel'

export default function NewsPanel({ game, view, selection, onSelectView, onSelectNode }: {
  game: GameState; view: NewsView; selection: ChainSelection | null
  onSelectView: (view: NewsView) => void; onSelectNode: (selection: ChainSelection | null) => void
}) {
  return <>
    <div className="news-view-switch" role="group" aria-label="뉴스 보기 방식">
      <button type="button" className={`news-view-button ${view === 'feed' ? 'is-active' : ''}`} aria-pressed={view === 'feed'} onClick={() => onSelectView('feed')}>
        <PixelIcon name="news" />발견한 뉴스
      </button>
      <button type="button" className={`news-view-button ${view === 'connections' ? 'is-active' : ''}`} aria-pressed={view === 'connections'} onClick={() => onSelectView('connections')}>
        <PixelIcon name="sparkle" />뉴스 관계도
      </button>
    </div>
    {view === 'connections' ? <NewsConnectionsPanel game={game} selection={selection} onSelect={onSelectNode} />
      : <TriggerNewsArchive game={game} onOpenConnections={onSelectNode} />}
  </>
}
