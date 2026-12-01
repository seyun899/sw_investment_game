import { useRef, useState } from 'react'
import type { GameState, SpecialChain } from '../../types/game'
import { getSpecialEventLabel } from '../../utils/eventChain'
import PixelIcon from './PixelIcon'
import SpecialEventDetails from './SpecialEventDetails'

export default function SpecialEventsPanel({ game, onOpenNews }: { game: GameState; onOpenNews?: (id: string) => void }) {
  const [preview, setPreview] = useState<SpecialChain | null>(null)
  const dialog = useRef<HTMLDialogElement>(null)
  const { news, chains } = game.eventChain
  const completed = chains.filter(chain => chain.occurrence).length

  function showEvent(chain: SpecialChain) {
    setPreview(chain)
    dialog.current?.showModal()
  }

  return <section className="special-catalog game-panel" aria-labelledby="special-catalog-heading">
    <div className="section-heading"><div><span className="section-eyebrow">SPECIAL EVENT COLLECTION</span><h2 id="special-catalog-heading">특수 이벤트</h2>
      <p>필요한 뉴스가 모두 모이면 사건이 발생합니다. 아직 밝혀지지 않은 정보는 ???로 표시됩니다.</p></div>
      <div className="collection-count"><strong>{completed}<span> / {chains.length}</span></strong><span>발생한 특수 이벤트</span></div>
    </div>
    {chains.length === 0 ? <p className="chain-empty">이 게임의 특수 이벤트 정보가 아직 없습니다.</p>
      : <div className="special-catalog-grid">{chains.map((chain, index) => {
        const occurrence = chain.occurrence
        const label = getSpecialEventLabel(chain, index + 1)
        return <article className={`special-catalog-card ${occurrence ? 'is-complete' : 'is-locked'}`} key={chain.id} aria-labelledby={`special-title-${chain.id}`}>
          <div className="special-card-top"><span>SPECIAL / {String(index + 1).padStart(2, '0')}</span><span>{occurrence ? `${occurrence.month}월 발생` : '미발생'}</span></div>
          <div className="special-card-cover"><span className="special-card-emblem" aria-hidden="true">{occurrence ? <PixelIcon name="sparkle" /> : <svg viewBox="0 0 40 48" fill="currentColor" shapeRendering="crispEdges"><path d="M12 2h16v4h4v4h4v12h4v24H0V22h4V10h4V6h4zm0 8v12h16V10zm4 20v8h8v-8z" fillRule="evenodd" /></svg>}</span>
            <span className="special-card-state">{occurrence ? '발생 완료' : '미지의 사건'}</span>
            <h3 id={`special-title-${chain.id}`}>{occurrence ? label : '???'}</h3>
            <p>{occurrence ? chain.description : '흩어진 소식을 모아 사건의 정체를 밝혀보세요.'}</p>
            {occurrence && <button className="special-card-details" type="button" onClick={() => showEvent(chain)} aria-haspopup="dialog">사건과 적용 효과 보기 <span aria-hidden="true">↗</span></button>}
          </div>
          <div className="special-card-requirements"><h4>필요한 뉴스 <span>{chain.discoveredCount}/{chain.requiredNewsIds.length}</span></h4>
            <progress max={chain.requiredNewsIds.length} value={chain.discoveredCount} aria-label={`${label} 뉴스 조건 ${chain.discoveredCount}/${chain.requiredNewsIds.length}`} />
            <ul>{chain.requiredNewsIds.map((id, newsIndex) => {
              const item = news.find(candidate => candidate.id === id)
              const found = item != null && item.discoveredMonth !== null
              return <li key={id} className={found ? 'is-found' : ''}><button type="button" className="special-required-news" disabled={!onOpenNews}
                aria-label={`${label} 필요 뉴스 ${newsIndex + 1}: ${found ? item.title : '미발견'}, 뉴스 관계도에서 보기`} onClick={() => onOpenNews?.(id)}>
                <span className="required-news-mark" aria-hidden="true">{found ? '◆' : '◇'}</span>
                <span><strong>{found ? item.title : '???'}</strong><small>{found ? `${item.discoveredMonth}월 발견` : '아직 발견하지 못한 소식'}</small></span>
                <span className="required-news-arrow" aria-hidden="true">↗</span>
              </button></li>
            })}</ul>
            <p>뉴스를 누르면 뉴스 탭의 관계도로 이동합니다.</p>
          </div>
        </article>
      })}</div>}
    <dialog ref={dialog} className="special-event-dialog" aria-label="발생한 특수 이벤트 상세" onClick={event => { if (event.target === event.currentTarget) event.currentTarget.close() }}>
      {preview && <div className="special-event-stage"><SpecialEventDetails chain={preview} news={news} assets={game.assets} />
        <form method="dialog"><button className="special-confirm" type="submit">확인</button></form></div>}
    </dialog>
  </section>
}
