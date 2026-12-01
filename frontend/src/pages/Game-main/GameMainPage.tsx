import { getAccessToken, clearAccessToken } from '../../services/auth'
import { useEffect, useReducer, useRef, useState } from 'react'
import AssetDetail from '../../components/Game-main/AssetDetail'
import AssetList from '../../components/Game-main/AssetList'
import AchievementsPanel from '../../components/Game-main/AchievementsPanel'
import GameHeader from '../../components/Game-main/GameHeader'
import GameResultPanel from '../../components/Game-main/GameResultPanel'
import GameNavigation from '../../components/Game-main/GameNavigation'
import MarketOverview from '../../components/Game-main/MarketOverview'
import NewsBanner from '../../components/Game-main/NewsBanner'
import EventsPanel from '../../components/Game-main/EventsPanel'
import NewsPanel from '../../components/Game-main/NewsPanel'
import PortfolioPanel from '../../components/Game-main/PortfolioPanel'
import RankingPanel from '../../components/Game-main/RankingPanel'
import TradePanel from '../../components/Game-main/TradePanel'
import SpecialEventsPanel from '../../components/Game-main/SpecialEventsPanel'
import TurnNotifications from '../../components/Game-main/TurnNotifications'
import AugmentChoiceDialog from '../../components/Game-main/AugmentChoiceDialog'
import DantaMiniGame from '../../components/Game-main/DantaMiniGame'
import MonthlySettlementPage from '../Monthly-settlement/MonthlySettlementPage'
import {
  assets as catalog, assetDetails,
} from '../../data/mockGameData'
import type { GameState } from '../../types/game'
import { acknowledgeSettlement, cancelDanta, advanceGameMonth, GameActionError, getGameSession, selectGameAugment, submitTrade, type GameSession } from '../../services/games'
import { getGameSummary, getMarketOverview, getPortfolioHoldings } from '../../utils/gameCalculations'
import { getTradeEstimate } from '../../utils/gameTransactions'
import { createGameMainState, gameMainReducer } from './gameMainState'
import { filterAssets, selectPriceHistory } from './gameUi'
import './GameMainPage.css'
import './EventChain.css'
import './AugmentChoice.css'
import './NewsFeed.css'

interface Props {
  gameId: string
  initialGame: GameState
  onNewGame: () => Promise<void>
}

export default function GameMainPage({ gameId, initialGame, onNewGame }: Props) {
  const [{ game, ui }, dispatch] = useReducer(gameMainReducer, initialGame, createGameMainState)
  const [rankingVersion, setRankingVersion] = useState(0)
  const [dantaOpen, setDantaOpen] = useState(false)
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
  const pendingAugments = game.pendingAugments ?? []
  const activeAugments = game.activeAugments ?? []
  const foundNews = game.eventChain.news.filter(news => news.discoveredMonth !== null).length

  const writing = useRef(false)
  const [pending, setPending] = useState<'trade' | 'month' | 'augment' | 'settlement' | null>(null)
  const [needsRefresh, setNeedsRefresh] = useState(false)
  const [monthNotice, setMonthNotice] = useState('')
  const [settlementError, setSettlementError] = useState('')
  const wasShowingSettlement = useRef(Boolean(initialGame.pendingSettlement))
  const refreshMessage = '저장된 게임을 확인할 수 없습니다. 새로고침해 주세요.'

  useEffect(() => {
    if (wasShowingSettlement.current && !game.pendingSettlement) {
      document.getElementById('game-content')?.focus({ preventScroll: true })
      window.scrollTo({ top: 0, left: 0 })
    }
    wasShowingSettlement.current = Boolean(game.pendingSettlement)
  }, [game.pendingSettlement])

  useEffect(() => {
    if (!initialGame.dantaSession) return
    let active = true
    cancelDanta(gameId).then(({ game: updated }) => {
      if (active) dispatch({ type: 'serverResult', game: updated, feedback: null })
    }).catch(() => {
      if (active) setNeedsRefresh(true)
    })
    return () => { active = false }
  }, [gameId, initialGame.dantaSession])

  function acceptDantaGame(updated: GameState) {
    dispatch({ type: 'serverResult', game: updated, feedback: null })
  }

  async function updateGame(kind: 'trade' | 'month' | 'augment' | 'settlement', request: () => Promise<GameSession>, tradeMessage?: string) {
    if (writing.current || needsRefresh) return
    writing.current = true
    setPending(kind)
    setMonthNotice('')
    setSettlementError('')
    try {
      const { game: updated } = await request()
      dispatch({ type: 'serverResult', game: updated, feedback: tradeMessage ? { kind: 'success', message: tradeMessage } : null })
    } catch (error) {
      const message = error instanceof GameActionError ? error.message : kind === 'trade'
        ? '주문 응답을 확인하지 못했습니다. 거래 내역을 확인해 주세요.'
          : kind === 'augment' ? '증강 선택 응답을 확인하지 못했습니다.' : kind === 'settlement' ? '정산 확인을 저장하지 못했습니다.' : '월 진행 응답을 확인하지 못했습니다.'
      const feedback = kind === 'trade' ? { kind: 'error' as const, message } : null
      try {
        const { game: updated } = await getGameSession(gameId)
        dispatch({ type: 'serverResult', game: updated, feedback })
        if (kind !== 'trade') {
          setMonthNotice(updated.currentMonth === game.currentMonth
            ? `${message} 현재 ${updated.currentMonth}월입니다.` : `저장된 ${updated.currentMonth}월 상태를 불러왔습니다.`)
        }
        if (kind === 'settlement') setSettlementError(message)
      } catch {
        setNeedsRefresh(true)
        dispatch({ type: 'serverResult', feedback })
      }
    } finally {
      writing.current = false
      setPending(null)
    }
  }

  function confirmTrade() {
    if (!selectedAsset || ui.quantityError || tradePreview.error) return
    const side = ui.tradeSide === 'buy' ? '매수' : '매도'
    return updateGame('trade', () => submitTrade(gameId, selectedAsset.id, ui.tradeSide, tradePreview.quantity),
      `${selectedAsset.name} ${tradePreview.quantity.toLocaleString('ko-KR')}주 ${side} 완료`)
  }

  function advanceMonth() {
    if (game.status === 'FINISHED' || game.currentMonth >= game.totalMonths || pendingAugments.length > 0) return
    return updateGame('month', () => advanceGameMonth(gameId, game.currentMonth))
  }

  function selectAugment(augmentId: string) {
    if (game.status === 'FINISHED' || game.currentMonth >= game.totalMonths) return
    return updateGame('augment', () => selectGameAugment(gameId, game.currentMonth, augmentId))
  }

  function confirmSettlement() {
    if (!game.pendingSettlement) return
    return updateGame('settlement', () => acknowledgeSettlement(gameId, game.pendingSettlement!.id))
  }

  function selectPortfolioAsset(assetId: string) {
    dispatch({ type: 'selectSection', section: '주식' })
    dispatch({ type: 'selectAsset', assetId })
    window.requestAnimationFrame(() => {
      const heading = document.getElementById('asset-detail-heading')
      heading?.focus({ preventScroll: true })
      heading?.scrollIntoView({ block: 'start', behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' })
    })
  }

  if (game.pendingSettlement) {
    return <MonthlySettlementPage key={game.pendingSettlement.id}
        report={game.pendingSettlement} finished={game.status === 'FINISHED'} busy={pending !== null || needsRefresh}
        error={needsRefresh ? refreshMessage : settlementError} onConfirm={() => void confirmSettlement()} />
  }

  return (
    <div className="game-main-page">
      <a className="skip-link" href="#game-content">게임 화면 바로가기</a>
      <div className="game-shell">
        <GameHeader summary={gameSummary} onAdvanceMonth={advanceMonth} busy={pending !== null || needsRefresh || game.status === 'FINISHED' || pendingAugments.length > 0 || dantaOpen} />
        <div className="game-panel event-status-bar">
          {getAccessToken() && <button className="filter-button" type="button" disabled={pending !== null || dantaOpen} onClick={() => {
            clearAccessToken()
            window.location.assign(window.location.pathname)
          }}>로그아웃</button>}
          <span>발견한 뉴스: <strong>{foundNews}건</strong></span>
          <span>적용 중 일반 이벤트: <strong>{activeAugments.length}개</strong></span>
          {activeAugments.map((aug, index) => (
            <span className="active-augment-chip" key={`${aug.id}-${index}`}>{aug.normalEvent?.questEvent && <span className="quest-augment-label">퀘스트</span>} {aug.title} · 결산 {aug.remainingMonths}회 남음</span>
          ))}
        </div>
        {Boolean(game.quests?.length) && <section className="game-panel event-status-bar" aria-label="게임 목표">
          {game.quests?.map(quest => <span key={quest.questId}>{quest.name} <strong>{quest.completed ? '달성' : '미달성'}</strong></span>)}
        </section>}
        <TurnNotifications key={gameId} game={game} gameId={gameId} onOpenNews={() => dispatch({ type: 'selectNewsView', view: 'feed' })}>
          {pendingAugments.length > 0 && <AugmentChoiceDialog key={game.currentMonth}
            month={game.currentMonth} augments={pendingAugments} busy={pending !== null} blocked={needsRefresh}
            notice={needsRefresh ? refreshMessage : monthNotice} onConfirm={selectAugment}
            onRefresh={() => window.location.reload()} />}
        </TurnNotifications>
        {needsRefresh ? <p className="session-notice" role="alert">{refreshMessage}</p>
          : (pending === 'month' || pending === 'augment' || monthNotice) && <p className="session-notice" role="status">
            {pending === 'month' ? '다음 달 시장을 불러오는 중입니다.' : pending === 'augment' ? '선택한 증강을 적용하는 중입니다.' : monthNotice}
          </p>}
        {!game.pendingSettlement && game.status === 'FINISHED' && game.currentMonth === game.totalMonths && <GameResultPanel onNewGame={onNewGame}
          gameId={gameId} totalAssets={gameSummary.totalAssets} returnRate={gameSummary.returnRate}
          onShowRanking={() => {
            setRankingVersion(version => version + 1)
            dispatch({ type: 'selectSection', section: '랭킹' })
          }} />}
        <GameNavigation section={ui.section} onSelect={(section) => dispatch({ type: 'selectSection', section })} />
        {(ui.section === '주식' || ui.section === '이벤트') && <NewsBanner event={game.marketEvent} />}
        <main id="game-content" tabIndex={-1} className="game-content" aria-label={`${ui.section} 화면`}>
          {dantaOpen && selectedAsset ? <DantaMiniGame gameId={gameId} asset={selectedAsset} game={game}
            onGameUpdate={acceptDantaGame} onClose={() => setDantaOpen(false)} /> : null}
          {!dantaOpen && ui.section === '주식' && <>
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
                onStartDanta={() => setDantaOpen(true)}
                dantaUsesMonth={game.dantaUsesMonth ?? 0}
                dantaDisabled={game.status === 'FINISHED' || pendingAugments.length > 0 || pending !== null || needsRefresh || (game.dantaUsesMonth ?? 0) >= 2}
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
                busy={pending === 'trade'}
                blocked={needsRefresh ? refreshMessage : pending === 'month' ? '월 진행 중입니다.' : pending === 'augment' ? '증강을 적용하는 중입니다.' : pendingAugments.length > 0 ? '이번 달 일반 이벤트를 먼저 선택해 주세요.' : undefined}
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
            selectedAssetId={ui.selectedAssetId}
            onSelectAsset={selectPortfolioAsset}
            onSelectTab={(tab) => dispatch({ type: 'selectPortfolioTab', tab })}
          />
          </>}
          {!dantaOpen && ui.section === '뉴스' && <NewsPanel game={game} view={ui.newsView} selection={ui.newsSelection}
            onSelectView={view => dispatch({ type: 'selectNewsView', view })}
            onSelectNode={selection => dispatch({ type: 'openNewsConnections', selection })} />}
          {!dantaOpen && ui.section === '이벤트' && <EventsPanel game={game} />}
          {!dantaOpen && ui.section === '랭킹' && <RankingPanel key={rankingVersion} />}
          {!dantaOpen && ui.section === '업적' && <AchievementsPanel game={game} />}
          {!dantaOpen && ui.section === '특수 이벤트' && <SpecialEventsPanel game={game} onOpenNews={id => dispatch({ type: 'openNewsConnections', selection: { kind: 'news', id } })} />}
        </main>
        <footer className="game-footer"><a href="?">시작 화면</a><span>GALAXY EXCHANGE <span className="footer-divider">/</span> 나만의 투자, 나만의 우주.</span><span>시작 자금 1,000만 원 <span className="footer-divider">·</span> 12개월 투자 시뮬레이션</span></footer>
      </div>
    </div>
  )
}
