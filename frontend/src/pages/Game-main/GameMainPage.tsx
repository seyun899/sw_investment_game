import { useReducer, useRef, useState } from 'react'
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
import { getGameSession, submitTrade, TradeRejectedError } from '../../services/games'
import { createMockMarketUpdate } from '../../services/mockMarket'
import { getGameSummary, getMarketOverview, getPortfolioHoldings } from '../../utils/gameCalculations'
import { getTradeEstimate } from '../../utils/gameTransactions'
import { createGameMainState, gameMainReducer } from './gameMainState'
import { filterAssets, selectPriceHistory } from './gameUi'
import './GameMainPage.css'

export default function GameMainPage({ gameId, initialGame }: { gameId: string; initialGame: GameState }) {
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

  const sendingTrade = useRef(false)
  const [trading, setTrading] = useState(false)
  const [needsRefresh, setNeedsRefresh] = useState(false)
  const [previewingMonth, setPreviewingMonth] = useState(false)
  const tradeBlock = needsRefresh ? '새로고침해 체결 내역을 확인한 뒤 주문해 주세요.'
    : previewingMonth ? '미리보기에서는 거래할 수 없습니다. 새로고침하면 저장된 월로 돌아갑니다.' : undefined

  async function confirmTrade() {
    if (sendingTrade.current || tradeBlock || !selectedAsset || ui.quantityError || tradePreview.error) return
    sendingTrade.current = true
    setTrading(true)
    try {
      const { game: updated } = await submitTrade(gameId, selectedAsset.id, ui.tradeSide, tradePreview.quantity)
      const side = ui.tradeSide === 'buy' ? '매수' : '매도'
      dispatch({ type: 'tradeResult', game: updated, feedback: {
        kind: 'success', message: `${selectedAsset.name} ${tradePreview.quantity.toLocaleString('ko-KR')}주 ${side} 완료`,
      } })
    } catch (error) {
      const message = error instanceof TradeRejectedError ? error.message : '주문 응답을 확인하지 못했습니다. 거래 내역을 확인해 주세요.'
      // An interrupted POST may have committed. Fetch the state without resending the order.
      try {
        const { game: updated } = await getGameSession(gameId)
        dispatch({ type: 'tradeResult', game: updated, feedback: { kind: 'error', message } })
      } catch {
        setNeedsRefresh(true)
        dispatch({ type: 'tradeResult', feedback: { kind: 'error', message } })
      }
    } finally {
      sendingTrade.current = false
      setTrading(false)
    }
  }

  function advanceMonth() {
    if (sendingTrade.current) return
    const update = createMockMarketUpdate(game)
    if (update) {
      dispatch({ type: 'advanceMonth', update })
      setPreviewingMonth(true)
    }
  }

  return (
    <div className="game-main-page">
      <a className="skip-link" href="#game-content">게임 화면 바로가기</a>
      <div className="game-shell">
        <GameHeader summary={gameSummary} onAdvanceMonth={advanceMonth} busy={trading} />
        <p className="session-notice">주문은 서버에 저장됩니다. 다음 달 진행은 가격 미리보기입니다.</p>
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
                busy={trading}
                blocked={tradeBlock}
                onConfirm={confirmTrade}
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
