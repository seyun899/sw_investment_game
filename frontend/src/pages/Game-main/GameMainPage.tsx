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
  assetCategories, assetDetails,
} from '../../data/mockGameData'
import { createMockMarketUpdate } from '../../services/mockMarket'
import { getGameSummary, getMarketOverview, getPortfolioHoldings } from '../../utils/gameCalculations'
import { getTradeEstimate } from '../../utils/gameTransactions'
import { createGameMainState, gameMainReducer } from './gameMainState'
import { filterAssets, selectPriceHistory } from './gameUi'
import './GameMainPage.css'

export default function GameMainPage() {
  const [{ game, ui }, dispatch] = useReducer(gameMainReducer, undefined, createGameMainState)
  const assets = game.assets
  const selectedAsset = assets.find((asset) => asset.id === ui.selectedAssetId)
  const detail = selectedAsset ? assetDetails[selectedAsset.id] : undefined
  const portfolioHoldings = getPortfolioHoldings(game)
  const gameSummary = getGameSummary(game, portfolioHoldings)
  const marketOverview = getMarketOverview(game)
  const holding = portfolioHoldings.find((item) => item.assetId === ui.selectedAssetId)
  const history = selectPriceHistory(game.histories[ui.selectedAssetId ?? ''] ?? [], ui.chartPeriod)
  const tradePreview = getTradeEstimate(game, ui.selectedAssetId, ui.tradeSide, ui.quantityInput)

  function advanceMonth() {
    const update = createMockMarketUpdate(game)
    if (update) dispatch({ type: 'advanceMonth', update })
  }

  return (
    <div className="game-main-page">
      <a className="skip-link" href="#game-content">게임 화면 바로가기</a>
      <div className="game-shell">
        <GameHeader summary={gameSummary} onAdvanceMonth={advanceMonth} />
        <div className="game-navigation"><nav className="game-menu" aria-label="게임 메뉴">{['주식', '뉴스', '랭킹', '유저'].map((item) => <button className={`menu-button ${item === '주식' ? 'is-active' : ''}`} type="button" aria-current={item === '주식' ? 'page' : undefined} aria-disabled="true" key={item}>{item}</button>)}</nav><span className="simulation-label"><PixelIcon name="sparkle" />VIRTUAL INVESTMENT SIMULATOR</span></div>
        <NewsBanner event={game.marketEvent} />
        <main id="game-content" className="game-content">
          <div className="trading-layout">
            <section className="market-panel game-panel" aria-labelledby="market-heading">
              <div className="panel-heading">
                <h2 id="market-heading">MARKET</h2>
                <span><span className="market-sentiment">{marketOverview.sentiment}</span> 가상 기업·ETF {assets.length}개</span>
              </div>
              <MarketOverview overview={marketOverview} assets={assets} />
              <AssetList
                assets={filterAssets(ui.category, assets)}
                categories={assetCategories}
                selectedAssetId={ui.selectedAssetId}
                selectedCategory={ui.category}
                onSelectAsset={(assetId) => dispatch({ type: 'selectAsset', assetId })}
                onSelectCategory={(category) => dispatch({ type: 'selectCategory', category })}
              />
            </section>
            <div className="detail-and-trade">
              {selectedAsset && detail ? <AssetDetail
                asset={selectedAsset}
                detail={detail}
                holding={holding}
                history={history}
                period={ui.chartPeriod}
                onSelectPeriod={(period) => dispatch({ type: 'selectPeriod', period })}
              /> : <section className="asset-detail game-panel chart-placeholder">종목을 선택해 상세 정보를 확인하세요.</section>}
              <TradePanel
                asset={selectedAsset}
                preview={tradePreview}
                side={ui.tradeSide}
                quantityInput={ui.quantityInput}
                quantityError={ui.quantityError}
                feedback={game.feedback}
                onSelectSide={(side) => dispatch({ type: 'selectTradeSide', side })}
                onQuantityChange={(value) => dispatch({ type: 'setQuantity', value })}
                onConfirm={() => dispatch({ type: 'executeTrade' })}
              />
            </div>
          </div>
          <PortfolioPanel
            holdings={portfolioHoldings}
            assets={assets}
            summary={gameSummary}
            trades={game.trades}
            activeTab={ui.portfolioTab}
            onSelectTab={(tab) => dispatch({ type: 'selectPortfolioTab', tab })}
          />
        </main>
        <footer className="game-footer"><span>GALAXY EXCHANGE <span className="footer-divider">/</span> 나만의 투자, 나만의 우주.</span><span>시작 자금 1,000만 원 <span className="footer-divider">·</span> 12개월 투자 시뮬레이션</span></footer>
      </div>
    </div>
  )
}
