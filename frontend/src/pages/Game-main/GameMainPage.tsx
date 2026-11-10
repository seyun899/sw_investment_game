import { useReducer } from 'react'
import AssetDetail from '../../components/Game-main/AssetDetail'
import AssetList from '../../components/Game-main/AssetList'
import GameHeader from '../../components/Game-main/GameHeader'
import MarketOverview from '../../components/Game-main/MarketOverview'
import NewsBanner from '../../components/Game-main/NewsBanner'
import PixelIcon from '../../components/Game-main/PixelIcon'
import PortfolioPanel from '../../components/Game-main/PortfolioPanel'
import TradePanel from '../../components/Game-main/TradePanel'
import {
  assetCategories, assetDetails, assets, gameSummary, marketEvent, marketOverview,
  mockTrades, portfolioHoldings,
} from '../../data/mockGameData'
import { filterAssets, gameUiReducer, getTradeEstimate, initialGameUiState, selectPriceHistory } from './gameUi'
import './GameMainPage.css'

export default function GameMainPage() {
  const [ui, dispatch] = useReducer(gameUiReducer, initialGameUiState)
  const selectedAsset = assets.find((asset) => asset.id === ui.selectedAssetId) ?? assets[0]
  const detail = assetDetails[selectedAsset.id]
  const holding = portfolioHoldings.find((item) => item.assetId === selectedAsset.id)
  const history = selectPriceHistory(detail.history, ui.chartPeriod)
  const tradePreview = getTradeEstimate(selectedAsset, ui.tradeSide, ui.quantityInput)

  return (
    <div className="game-main-page">
      <a className="skip-link" href="#game-content">게임 화면 바로가기</a>
      <div className="game-shell">
        <GameHeader summary={gameSummary} />
        <div className="game-navigation"><nav className="game-menu" aria-label="게임 메뉴">{['주식', '뉴스', '랭킹', '유저'].map((item) => <button className={`menu-button ${item === '주식' ? 'is-active' : ''}`} type="button" aria-current={item === '주식' ? 'page' : undefined} aria-disabled="true" key={item}>{item}</button>)}</nav><span className="simulation-label"><PixelIcon name="sparkle" />VIRTUAL INVESTMENT SIMULATOR</span></div>
        <NewsBanner event={marketEvent} />
        <main id="game-content" className="game-content">
          <div className="trading-layout">
            <section className="market-panel game-panel" aria-labelledby="market-heading">
              <div className="panel-heading">
                <h2 id="market-heading">MARKET</h2>
                <span><span className="market-sentiment">{marketOverview.sentiment}</span> 가상 기업·ETF {assets.length}개</span>
              </div>
              <MarketOverview overview={marketOverview} assets={assets} />
              <AssetList
                assets={filterAssets(ui.category)}
                categories={assetCategories}
                selectedAssetId={selectedAsset.id}
                selectedCategory={ui.category}
                onSelectAsset={(assetId) => dispatch({ type: 'selectAsset', assetId })}
                onSelectCategory={(category) => dispatch({ type: 'selectCategory', category })}
              />
            </section>
            <div className="detail-and-trade">
              <AssetDetail
                asset={selectedAsset}
                detail={detail}
                holding={holding}
                history={history}
                period={ui.chartPeriod}
                onSelectPeriod={(period) => dispatch({ type: 'selectPeriod', period })}
              />
              <TradePanel
                asset={selectedAsset}
                preview={tradePreview}
                side={ui.tradeSide}
                quantityInput={ui.quantityInput}
                onSelectSide={(side) => dispatch({ type: 'selectTradeSide', side })}
                onQuantityChange={(value) => dispatch({ type: 'setQuantity', value })}
              />
            </div>
          </div>
          <PortfolioPanel
            holdings={portfolioHoldings}
            assets={assets}
            summary={gameSummary}
            trades={mockTrades}
            activeTab={ui.portfolioTab}
            onSelectTab={(tab) => dispatch({ type: 'selectPortfolioTab', tab })}
          />
        </main>
        <footer className="game-footer"><span>GALAXY EXCHANGE <span className="footer-divider">/</span> 나만의 투자, 나만의 우주.</span><span>시작 자금 1,000만 원 <span className="footer-divider">·</span> 12개월 투자 시뮬레이션</span></footer>
      </div>
    </div>
  )
}
