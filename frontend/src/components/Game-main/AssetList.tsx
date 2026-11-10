import type { AssetCategory, GameAsset } from '../../data/mockGameData'
import { formatWon } from './formatters'
import PriceChange from './PriceChange'

interface AssetListProps {
  assets: GameAsset[]
  categories: Array<'전체' | AssetCategory>
  selectedAssetId: string
}

function Sparkline({ values, isUp }: { values: number[]; isUp: boolean }) {
  const points = values.map((value, index) => `${3 + index * 5.8},${34 - value}`).join(' ')
  return <svg className={`asset-sparkline ${isUp ? 'up' : 'down'}`} viewBox="0 0 70 36" fill="none" aria-hidden="true"><polyline points={points} stroke="currentColor" strokeWidth="1.8" strokeLinejoin="miter" /></svg>
}

export default function AssetList({ assets, categories, selectedAssetId }: AssetListProps) {
  return (
    <>
      <div className="asset-filters" role="group" aria-label="자산 카테고리">
        {categories.map((category) => <button className={`filter-button ${category === '전체' ? 'is-active' : ''}`} type="button" aria-pressed={category === '전체'} aria-disabled="true" key={category}>{category}</button>)}
      </div>
      <ul className="asset-list" aria-label="전체 투자 종목" tabIndex={0}>
        {assets.map((asset) => (
          <li className={`asset-row ${asset.id === selectedAssetId ? 'is-selected' : ''}`} key={asset.id} aria-current={asset.id === selectedAssetId ? 'true' : undefined}>
            <span className="asset-identity"><span className="category-square" data-category={asset.category} aria-hidden="true" /><span><strong>{asset.name}</strong><span className="asset-meta">{asset.category}<span> / {asset.symbol}</span></span></span></span>
            <Sparkline values={asset.trend} isUp={asset.changeRate > 0} />
            <span className="asset-price"><strong>{formatWon(asset.price)}</strong><PriceChange rate={asset.changeRate} /></span>
          </li>
        ))}
      </ul>
      <div className="market-footnote"><span className="status-dot" />{assets.length}개 종목<span>전월 대비 변동률</span></div>
    </>
  )
}
