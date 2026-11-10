import type { GameAsset, MarketOverviewData } from '../../types/game'
import PriceChange from './PriceChange'

interface MarketOverviewProps {
  overview: MarketOverviewData
  assets: GameAsset[]
}

export default function MarketOverview({ overview, assets }: MarketOverviewProps) {
  return (
    <div className="market-overview">
      <div className="market-index"><span>GALAXY INDEX</span><div><strong>{overview.index.toFixed(1)}</strong><PriceChange rate={overview.changeRate} /></div></div>
      <div className="market-movers">
        {[
          { title: '상승 TOP 3', ids: overview.gainers, className: 'up' },
          { title: '하락 TOP 3', ids: overview.losers, className: 'down' },
        ].map((group) => (
          <div className="mover-group" key={group.title}>
            <h3 className={group.className}>{group.title}</h3>
            <ul>{group.ids.length === 0 && <li className="empty-movers">아직 변동이 없습니다.</li>}{group.ids.map((id) => {
              const asset = assets.find((item) => item.id === id)
              return asset ? <li key={id}><span>{asset.name}</span><PriceChange rate={asset.changeRate} /></li> : null
            })}</ul>
          </div>
        ))}
      </div>
    </div>
  )
}
