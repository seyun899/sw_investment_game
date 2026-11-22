import { useReducer } from 'react'
import AssetDetail from '../../components/Game-main/AssetDetail'
import AssetList from '../../components/Game-main/AssetList'
import AchievementsPanel from '../../components/Game-main/AchievementsPanel'
import GameHeader from '../../components/Game-main/GameHeader'
import GameNavigation from '../../components/Game-main/GameNavigation'
import MarketOverview from '../../components/Game-main/MarketOverview'
import NewsBanner from '../../components/Game-main/NewsBanner'
import NewsPanel from '../../components/Game-main/NewsPanel'
import PortfolioPanel from '../../components/Game-main/PortfolioPanel'
import RankingPanel from '../../components/Game-main/RankingPanel'
import TradePanel from '../../components/Game-main/TradePanel'
import {
  assets as catalog, assetDetails,
} from '../../data/mockGameData'
import type { GameState } from '../../types/game'
import { createMockMarketUpdate } from '../../services/mockMarket'
import { getGameSummary, getMarketOverview, getPortfolioHoldings } from '../../utils/gameCalculations'
import { getTradeEstimate } from '../../utils/gameTransactions'
import { createGameMainState, gameMainReducer } from './gameMainState'
import { filterAssets, selectPriceHistory } from './gameUi'
import './GameMainPage.css'

export default function GameMainPage({ initialGame }: { initialGame: GameState }) {
  const [{ game, ui }, dispatch] = useReducer(gameMainReducer, initialGame, createGameMainState)
  const assets = game.assets
  const selectedAsset = assets.find((asset) => asset.id === ui.selectedAssetId)
  const catalogAsset = catalog.find((asset) => asset.symbol === selectedAsset?.symbol)
  const detail = catalogAsset ? assetDetails[catalogAsset.id] : undefined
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
        <p className="session-notice">거래와 월 진행은 현재 화면에서만 적용됩니다. 이어하기는 서버에 저장된 상태를 불러옵니다.</p>
        <GameNavigation section={ui.section} onSelect={(section) => dispatch({ type: 'selectSection', section })} />
        <NewsBanner event={game.marketEvent} />
        <main id="game-content" className="game-content" aria-label={`${ui.section} 화면`}>
          {ui.section === '주식' && <>
          <div className="trading-layout">
            <section className="market-panel game-panel" aria-labelledby="market-heading">
              <div className="panel-heading">
                <h2 id="market-heading">MARKET</h2>
                <span><span className="market-sentiment">{marketOverview.sentiment}</span> 가상 기업·ETF {assets.length}개</span>
              </div>
              <MarketOverview overview={marketOverview} assets={assets} />
              <AssetList
                assets={filterAssets(ui.category, assets)}
                categories={['전체', ...new Set(assets.map(asset => asset.category))]}
                selectedAssetId={ui.selectedAssetId}
                selectedCategory={ui.category}
                onSelectAsset={(assetId) => dispatch({ type: 'selectAsset', assetId })}
                onSelectCategory={(category) => dispatch({ type: 'selectCategory', category })}
              />
            </section>
            <div className="detail-and-trade">
              {selectedAsset ? <AssetDetail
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
          </>}
          {ui.section === '뉴스' && <NewsPanel game={game} onSelectEvent={(eventId) => dispatch({ type: 'selectEvent', eventId })} />}
          {ui.section === '랭킹' && <RankingPanel />}
          {ui.section === '업적' && <AchievementsPanel game={game} />}
        </main>
        <footer className="game-footer"><a href="?">시작 화면</a><span>GALAXY EXCHANGE <span className="footer-divider">/</span> 나만의 투자, 나만의 우주.</span><span>시작 자금 1,000만 원 <span className="footer-divider">·</span> 12개월 투자 시뮬레이션</span></footer>
      </div>
    </div>
  )
}
