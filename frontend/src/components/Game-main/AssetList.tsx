import type { AssetFilter, GameAsset } from '../../data/mockGameData'
import { formatWon } from './formatters'
import PriceChange from './PriceChange'

interface AssetListProps {
  assets: GameAsset[]
  categories: AssetFilter[]
  selectedAssetId: string | null
  selectedCategory: AssetFilter
  onSelectAsset: (assetId: string) => void
  onSelectCategory: (category: AssetFilter) => void
}

function Sparkline({ values, changeRate }: { values: number[]; changeRate: number }) {
  const low = Math.min(...values)
  const high = Math.max(...values)
  const points = values.map((value, index) => `${values.length === 1 ? 35 : 3 + index / (values.length - 1) * 64},${high === low ? 18 : 31 - (value - low) / (high - low) * 26}`).join(' ')
  return <svg className={`asset-sparkline ${changeRate === 0 ? 'flat' : changeRate > 0 ? 'up' : 'down'}`} viewBox="0 0 70 36" fill="none" aria-hidden="true">{values.length === 1 ? <rect x="33" y="16" width="4" height="4" fill="currentColor" /> : <polyline points={points} stroke="currentColor" strokeWidth="1.8" strokeLinejoin="miter" />}</svg>
}

export default function AssetList({
  assets,
  categories,
  selectedAssetId,
  selectedCategory,
  onSelectAsset,
  onSelectCategory,
}: AssetListProps) {
  return (
    <>
      <div className="asset-filters" role="group" aria-label="자산 카테고리">
        {categories.map((category) => (
          <button
            className={`filter-button ${category === selectedCategory ? 'is-active' : ''}`}
            type="button"
            aria-pressed={category === selectedCategory}
            onClick={() => onSelectCategory(category)}
            key={category}
          >
            {category}
          </button>
        ))}
      </div>
      <ul className="asset-list" aria-label="투자 종목 목록" tabIndex={0} key={selectedCategory}>
        {assets.map((asset) => (
          <li key={asset.id}>
            <button
              className={`asset-row ${asset.id === selectedAssetId ? 'is-selected' : ''}`}
              type="button"
              aria-pressed={asset.id === selectedAssetId}
              onClick={() => onSelectAsset(asset.id)}
            >
              <span className="asset-identity">
                <span className="category-square" data-category={asset.category} aria-hidden="true" />
                <span>
                  <strong>{asset.name}</strong>
                  <span className="asset-meta">{asset.category}<span> / {asset.symbol}</span></span>
                </span>
              </span>
              <Sparkline values={asset.trend} changeRate={asset.changeRate} />
              <span className="asset-price">
                <strong>{formatWon(asset.price)}</strong>
                <PriceChange rate={asset.changeRate} />
              </span>
            </button>
          </li>
        ))}
      </ul>
      <div className="market-footnote"><span className="status-dot" />{assets.length}개 종목<span>전월 대비 변동률</span></div>
    </>
  )
}
