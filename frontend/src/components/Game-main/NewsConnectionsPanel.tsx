import { useEffect, useRef, useState } from 'react'
import type { GameState } from '../../types/game'
import { getChainConnections, getSpecialEventLabel } from '../../utils/eventChain'
import SpecialEventDetails from './SpecialEventDetails'
import type { ChainSelection } from '../../pages/Game-main/gameUi'

export default function NewsConnectionsPanel({ game, selection = null, onSelect = () => {} }: {
  game: GameState; selection?: ChainSelection | null; onSelect?: (selection: ChainSelection | null) => void
}) {
  const setSelection = onSelect
  const [zoom, setZoom] = useState(1)
  const nodes = useRef(new Map<string, HTMLButtonElement>())
  const { news, chains } = game.eventChain
  const edges = getChainConnections(game)
  const height = Math.max(720, 96 + news.length * 84, 100 + chains.length * 190)
  const newsY = (index: number) => 70 + index * 84
  const eventY = (index: number) => 105 + index * ((height - 220) / Math.max(1, chains.length - 1))
  const focusedNews = new Set(selection?.kind === 'news' ? [selection.id]
    : chains.find(chain => chain.id === selection?.id)?.requiredNewsIds ?? [])
  const focusedEvents = new Set(selection?.kind === 'event' ? [selection.id]
    : edges.filter(edge => edge.newsId === selection?.id).map(edge => edge.eventId))
  const selectedNews = selection?.kind === 'news' ? news.find(item => item.id === selection.id) : undefined
  const selectedChain = selection?.kind === 'event' ? chains.find(item => item.id === selection.id) : undefined

  const selectedKind = selection?.kind, selectedId = selection?.id
  useEffect(() => {
    if (!selectedKind || !selectedId) return
    const node = nodes.current.get(`${selectedKind}:${selectedId}`)
    node?.scrollIntoView({ block: 'center', inline: 'center' })
    node?.focus({ preventScroll: true })
  }, [selectedKind, selectedId, zoom])

  return <section className="chain-panel game-panel" aria-labelledby="special-heading">
    <div className="section-heading"><div><span className="section-eyebrow">GALAXY SIGNAL NETWORK</span>
      <h2 id="special-heading">뉴스 관계도</h2><p>뉴스를 누르면 해당 소식과 연결된 사건을 확인할 수 있습니다.</p></div>
      <div className="chain-totals"><span>발견한 뉴스 <strong>{news.filter(item => item.discoveredMonth !== null).length}/{news.length}</strong></span>
        <span>발생한 사건 <strong>{chains.filter(chain => chain.occurrence).length}/{chains.length}</strong></span></div>
    </div>
    <div className="chain-toolbar"><p><span className="chain-legend-found">◆ 발견</span> ◇ 미발견 <span className="chain-legend-complete">◆ 발생 완료</span></p>
      <div role="group" aria-label="관계도 확대 축소">
        <button type="button" className="filter-button" onClick={() => setZoom(value => Math.max(0.65, value - 0.1))} disabled={zoom <= 0.65} aria-label="관계도 축소">−</button>
        <button type="button" className="filter-button" onClick={() => setZoom(1)} aria-label="관계도 배율 초기화">{Math.round(zoom * 100)}%</button>
        <button type="button" className="filter-button" onClick={() => setZoom(value => Math.min(1.3, value + 0.1))} disabled={zoom >= 1.3} aria-label="관계도 확대">+</button>
      </div>
    </div>
    {news.length === 0 ? <p className="chain-empty">이 게임의 뉴스 관계도 정보가 아직 없습니다.</p> : <div className="chain-workspace">
      <div className="chain-scroll" tabIndex={0} role="region" aria-label="뉴스와 특수 이벤트 관계도. 스크롤하여 모든 노드를 확인하세요.">
        <div style={{ width: 920 * zoom, height: height * zoom }}>
          <div className="chain-canvas" style={{ width: 920, height, transform: `scale(${zoom})` }}>
            <span className="chain-column-label" style={{ left: 28 }}>NEWS SIGNALS</span><span className="chain-column-label" style={{ left: 608 }}>SPECIAL EVENTS</span>
            <svg className="chain-lines" width="920" height={height} aria-hidden="true">
              {edges.map(edge => {
                const source = news.findIndex(item => item.id === edge.newsId)
                const target = chains.findIndex(item => item.id === edge.eventId)
                const found = news[source].discoveredMonth !== null
                const complete = chains[target].occurrence !== null
                const focus = !selection || (focusedNews.has(edge.newsId) && focusedEvents.has(edge.eventId))
                const y1 = newsY(source) + 30, y2 = eventY(target) + 48
                return <path key={`${edge.newsId}-${edge.eventId}`} data-news-id={edge.newsId} data-event-id={edge.eventId}
                  className={`chain-line ${found ? 'is-found' : ''} ${complete ? 'is-complete' : ''} ${focus ? '' : 'is-dim'}`}
                  d={`M 308 ${y1} C 425 ${y1}, 487 ${y2}, 608 ${y2}`} />
              })}
            </svg>
            {news.map((item, index) => {
              const found = item.discoveredMonth !== null
              const count = edges.filter(edge => edge.newsId === item.id).length
              return <button key={item.id} type="button" data-news-node={item.id}
                ref={node => { if (node) nodes.current.set(`news:${item.id}`, node); else nodes.current.delete(`news:${item.id}`) }}
                className={`signal-node ${found ? 'is-found' : ''} ${selection?.id === item.id ? 'is-selected' : ''}`}
                style={{ left: 28, top: newsY(index) }} aria-pressed={selection?.id === item.id}
                onClick={() => setSelection({ kind: 'news', id: item.id })}>
                <span className="node-number">{String(index + 1).padStart(2, '0')}</span>
                <span className="node-copy"><strong>{found ? item.title : '???'}</strong><small>{found ? `${item.discoveredMonth}월 발견` : '미발견'}{count > 1 ? ` · 공통 뉴스 ${count}개 연결` : ''}</small></span>
                <span className="node-port" aria-hidden="true">{found ? '◆' : '◇'}</span>
              </button>
            })}
            {chains.map((chain, index) => <button key={chain.id} type="button" data-event-node={chain.id}
              ref={node => { if (node) nodes.current.set(`event:${chain.id}`, node); else nodes.current.delete(`event:${chain.id}`) }}
              className={`special-node ${chain.occurrence ? 'is-complete' : ''} ${selection?.id === chain.id ? 'is-selected' : ''}`}
              style={{ left: 608, top: eventY(index) }} aria-pressed={selection?.id === chain.id}
              onClick={() => setSelection({ kind: 'event', id: chain.id })}>
              <span className="special-node-label">{chain.occurrence ? `${chain.occurrence.month}월 발생 완료` : `UNKNOWN EVENT ${String(index + 1).padStart(2, '0')}`}</span>
              <strong>{chain.occurrence ? chain.title : '???'}</strong>
              <span className="node-progress"><span style={{ width: `${chain.discoveredCount / chain.requiredNewsIds.length * 100}%` }} /></span>
              <small>뉴스 조건 {chain.discoveredCount}/{chain.requiredNewsIds.length}</small>
            </button>)}
          </div>
        </div>
      </div>
      <aside className="chain-inspector" aria-label="선택한 노드 상세" aria-live="polite">
        {selectedChain ? <SpecialEventDetails chain={selectedChain} news={news} assets={game.assets} />
          : selectedNews ? <div className="chain-detail-content"><span className="section-eyebrow">NEWS SIGNAL</span>
            <h3>{selectedNews.title ?? '???'}</h3><p>{selectedNews.description ?? '아직 발견하지 못한 소식입니다.'}</p>
            <p>{selectedNews.discoveredMonth !== null ? `${selectedNews.discoveredMonth}월 최초 발견` : '미발견'}</p>
            <h4>연결된 사건</h4><ul className="chain-requirements">{chains.map((chain, index) => ({ chain, number: index + 1 })).filter(({ chain }) => chain.requiredNewsIds.includes(selectedNews.id)).map(({ chain, number }) => <li key={chain.id}>
              <button type="button" onClick={() => setSelection({ kind: 'event', id: chain.id })}>{getSpecialEventLabel(chain, number)} · {chain.discoveredCount}/{chain.requiredNewsIds.length}</button>
            </li>)}</ul><p className="chain-hint">공통 뉴스는 사건이 발생해도 유지됩니다.</p></div>
            : <div className="chain-detail-content"><span className="section-eyebrow">SIGNAL EXPLORER</span><h3>연결을 따라가 보세요</h3>
              <p>노드를 누르면 연결선이 강조됩니다. 발견한 뉴스의 내용과 사건의 진행도를 확인할 수 있습니다.</p>
              <p>뉴스에는 등급이나 직접적인 시장 효과가 없습니다. 사건의 조건이 모두 모이면 자동으로 효과가 적용됩니다.</p></div>}
        {selection && <button type="button" className="filter-button" onClick={() => setSelection(null)}>연결 전체 보기</button>}
      </aside>
    </div>}
  </section>
}
