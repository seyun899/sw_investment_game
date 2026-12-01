import type { EventChainState, GameAsset, SpecialChain } from '../../types/game'

export default function SpecialEventDetails({ chain, news, assets = [] }: {
  chain: SpecialChain; news: EventChainState['news']; assets?: GameAsset[]
}) {
  const occurrence = chain.occurrence
  return <div className="chain-detail-content">
    <span className="section-eyebrow">{occurrence ? 'SPECIAL EVENT' : 'UNKNOWN SIGNAL'}</span>
    <h3>{occurrence ? chain.title : '???'}</h3>
    <p>{occurrence ? chain.description : '뉴스를 발견하면 연결된 사건의 조건이 채워집니다. 모든 조건을 만족하면 자동으로 발생합니다.'}</p>
    <h4>뉴스 조건 · {chain.discoveredCount}/{chain.requiredNewsIds.length}</h4>
    <ul className="chain-requirements">{chain.requiredNewsIds.map(id => {
      const item = news.find(entry => entry.id === id)
      return <li key={id} className={item?.discoveredMonth != null ? 'is-found' : ''}>
        <span aria-hidden="true">{item?.discoveredMonth != null ? '◆' : '◇'}</span>
        {item?.title ?? '???'} <small>{item?.discoveredMonth != null ? `${item.discoveredMonth}월 발견` : '미발견'}</small>
      </li>
    })}</ul>
    {occurrence && <>
      <h4>{occurrence.month}월 종료 · 적용된 효과</h4>
      <ul className="chain-effects">{occurrence.effects.map((effect, index) => <li key={index}>
        {effect.category} <strong className={Number(effect.rate) >= 0 ? 'up' : 'down'}>
          {Number(effect.rate) >= 0 ? '+' : ''}{Number((Number(effect.rate) * 100).toFixed(2))}%
        </strong>
      </li>)}
        {occurrence.cashDelta !== 0 && <li>현금 <strong>{occurrence.cashDelta > 0 ? '+' : ''}{occurrence.cashDelta.toLocaleString('ko-KR')}원</strong></li>}
        <li>추가 경과 <strong>{occurrence.extraMonthsSkipped}개월</strong></li>
      </ul>
      {occurrence.extraMonthsSkipped > 0 && <p className="chain-skip-note">복구 기간의 결산이 완료됐습니다. 해당 달의 거래와 증강 선택 기회가 생략됐습니다.</p>}
      <details className="chain-price-details"><summary>실제 가격 반영 · {occurrence.priceChanges.length}종목</summary>
        <ul>{occurrence.priceChanges.map(change => <li key={change.assetId}>
          <span>{assets.find(asset => asset.id === change.assetId)?.name ?? change.assetId}</span>
          <span>{change.before.toLocaleString('ko-KR')} → {change.after.toLocaleString('ko-KR')}원</span>
        </li>)}</ul>
      </details>
    </>}
  </div>
}
