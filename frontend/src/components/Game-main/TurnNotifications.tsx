import { useEffect, useRef, useState } from 'react'
import type { ReactNode } from 'react'
import type { GameState } from '../../types/game'
import { readAcknowledgements } from '../../utils/eventChain'
import SpecialEventDetails from './SpecialEventDetails'
import PixelIcon from './PixelIcon'

export default function TurnNotifications({ game, gameId, children, onOpenNews }: { game: GameState; gameId: string; children?: ReactNode; onOpenNews?: () => void }) {
  const [seen, setSeen] = useState(() => {
    try { return readAcknowledgements(typeof window === 'undefined' ? undefined : window.localStorage, gameId) }
    catch { return readAcknowledgements(undefined, gameId) }
  })
  const dialog = useRef<HTMLDialogElement>(null)
  const queue = game.eventChain.chains.filter(chain => chain.occurrence && !seen.events.includes(chain.id))
  const current = queue[0]
  const freshNews = game.eventChain.news.filter(news => news.discoveredMonth !== null && !seen.news.includes(news.id))

  useEffect(() => {
    if (current && !dialog.current?.open) dialog.current?.showModal()
  }, [current])

  function acknowledge(kind: 'events' | 'news', ids: string[]) {
    const next = { ...seen, [kind]: [...new Set([...seen[kind], ...ids])] }
    setSeen(next)
    try { window.localStorage.setItem(`galaxy-events:${gameId}`, JSON.stringify(next)) } catch { /* Keep this session usable without storage. */ }
  }

  function confirmEvent() {
    if (!current) return
    acknowledge('events', [current.id])
    if (queue.length === 1) dialog.current?.close()
  }

  return <>
    {freshNews.length > 0 && <aside className="new-signals game-panel" aria-label="신규 뉴스 알림" role="status">
      <div className="new-signals-copy"><PixelIcon name="news" /><div><span className="section-eyebrow">NEW SIGNAL</span><strong>새로운 뉴스 {freshNews.length}건이 도착했습니다</strong>
        <p>뉴스 탭에서 도착한 소식과 내용을 확인하세요.</p></div></div>
      <div className="new-signals-actions">{onOpenNews && <button className="filter-button is-active" type="button" onClick={() => {
        acknowledge('news', freshNews.map(news => news.id))
        onOpenNews()
      }}>뉴스 보기 ↗</button>}
      <button className="filter-button" type="button" onClick={() => acknowledge('news', freshNews.map(news => news.id))}>알림 닫기</button></div>
    </aside>}
    <dialog className="special-event-dialog" ref={dialog} aria-label="특수 이벤트 발생" onCancel={event => { event.preventDefault(); confirmEvent() }}>
      {current && <div className="special-event-stage"><div className="special-event-heading"><span>◆ SPECIAL EVENT ◆</span><p>연결된 신호가 하나의 사건이 되었습니다</p></div>
        <SpecialEventDetails chain={current} news={game.eventChain.news} assets={game.assets} />
        <button type="button" className="special-confirm" onClick={confirmEvent}>확인{queue.length > 1 ? ` · 다음 사건 ${queue.length - 1}건` : ''}</button>
      </div>}
    </dialog>
    {queue.length === 0 && children}
  </>
}
