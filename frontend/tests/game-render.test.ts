import assert from 'node:assert/strict'
import { test } from 'node:test'
import { createElement, isValidElement } from 'react'
import type { ReactElement, ReactNode } from 'react'
import { renderToStaticMarkup } from 'react-dom/server'
import { createServer } from 'vite'
import { assetCategories, assetDetails } from '../src/data/mockGameData.ts'
import { newsEvents } from '../src/data/newsEvents.ts'
import { eventCards } from '../src/data/eventCards.ts'
import { createGameMainState, gameMainReducer } from '../src/pages/Game-main/gameMainState.ts'
import type { GameMainAction } from '../src/pages/Game-main/gameMainState.ts'
import { filterAssets, selectPriceHistory } from '../src/pages/Game-main/gameUi.ts'
import { createMockMarketUpdate } from '../src/services/mockMarket.ts'
import { getGameSummary, getPortfolioHoldings } from '../src/utils/gameCalculations.ts'
import { getTradeEstimate } from '../src/utils/gameTransactions.ts'
import { formatSignedWon, formatWon } from '../src/components/Game-main/formatters.ts'
import type { MonthlySettlementReport } from '../src/types/game.ts'

test('정산 종목 평가액 증감은 현재 수량에 대한 가격 변화만 반영하고 현재가에 등락 색상을 표시한다', async () => {
  const server = await createServer({ server: { middlewareMode: true, hmr: false }, appType: 'custom' })
  try {
    const Page = (await server.ssrLoadModule('/src/pages/Monthly-settlement/MonthlySettlementPage.tsx')).default
    const cases = [
      { name: '추가 매수', previousQuantity: 1, quantity: 5, previousPrice: 100, price: 110 },
      { name: '부분 매도', previousQuantity: 10, quantity: 2, previousPrice: 100, price: 80 },
      { name: '가격 동일', previousQuantity: 0, quantity: 3, previousPrice: 100, price: 100 },
      { name: '전량 매도', previousQuantity: 5, quantity: 0, previousPrice: 100, price: 90 },
    ]
    const report: MonthlySettlementReport = {
      id: 'report', fromMonth: 1, toMonth: 2, partial: false,
      previousCash: 0, cash: 0, previousHoldingsValue: 0, holdingsValue: 0,
      previousTotalAssets: 0, totalAssets: 0, totalChange: 0, changeRate: 0,
      stockProfit: 0, realizedProfit: 0, unrealizedChange: 0, dantaProfit: 0, cashChange: 0,
      dantaResults: [], cashEntries: [],
      positions: cases.map((item, index) => ({ ...item, assetId: String(index), category: '기술',
        previousValue: item.previousPrice * item.previousQuantity,
        value: item.price * item.quantity,
        valueChange: item.price * item.quantity - item.previousPrice * item.previousQuantity })),
    }
    const html = renderToStaticMarkup(createElement(Page, { report, finished: false, busy: false, error: '', onConfirm: () => {} }))
    assert.match(html, /<main class="monthly-settlement"/)
    assert.doesNotMatch(html, /<dialog|aria-modal/)
    assert.match(html, /총 4종목/)
    assert.match(html, /class="settlement-position-list" role="region" aria-labelledby="settlement-positions-title" aria-describedby="settlement-position-note" tabindex="0"/)
    assert.match(html, /aria-label="정산 완료"/)
    assert.match(html, /class="settlement-background-chart"[^>]*aria-hidden="true"/)
    const manyReport = { ...report, positions: Array.from({ length: 24 }, (_, index) => ({
      ...report.positions[0], assetId: String(index), name: `보유 종목 ${index + 1}`,
    })) }
    const manyHtml = renderToStaticMarkup(createElement(Page, { report: manyReport, finished: false, busy: false, error: '', onConfirm: () => {} }))
    assert.match(manyHtml, /총 24종목/)
    assert.equal((manyHtml.match(/class="settlement-stock"/g) ?? []).length, 24)
    assert.match(manyHtml, /보유 종목 24/)
    const emptyHtml = renderToStaticMarkup(createElement(Page, { report: { ...report, positions: [] }, finished: false, busy: false, error: '', onConfirm: () => {} }))
    assert.match(emptyHtml, /총 0종목/)
    assert.doesNotMatch(emptyHtml, /class="settlement-position-list"/)
    const positions = html.split('<div class="settlement-stock">').slice(1).map(part => part.split('</section>')[0])
    assert.match(positions[0], /class="settlement-up">→<\/span>/)
    assert.match(positions[0], /class="settlement-up">₩ 110<\/strong>/)
    assert.match(positions[0], /class="settlement-up">\+₩ 50<\/strong>/)
    assert.match(positions[0], /₩ 500 → ₩ 550/)
    assert.doesNotMatch(positions[0], /\+₩ 450/)
    assert.match(positions[1], /class="settlement-down">₩ 80<\/strong>/)
    assert.match(positions[1], /class="settlement-down">−₩ 40<\/strong>/)
    assert.doesNotMatch(positions[1], /−₩ 840/)
    assert.match(positions[2], /<strong class="">₩ 100<\/strong>/)
    assert.match(positions[2], /<strong class="">\+₩ 0<\/strong>/)
    assert.match(positions[3], /class="settlement-down">₩ 90<\/strong>/)
    assert.match(positions[3], /<strong class="">\+₩ 0<\/strong>/)
    assert.match(positions[3], /₩ 0 → ₩ 0/)
    assert.equal(report.positions[0].valueChange, 450, '저장된 집계값은 변경하지 않는다')
    const GameMainPage = (await server.ssrLoadModule('/src/pages/Game-main/GameMainPage.tsx')).default
    const initialGame = { ...createGameMainState().game, pendingSettlement: report }
    const props = { initialGame, gameId: '11111111-2222-4333-8444-555555555555', onNewGame: async () => {} }
    const settlementScreen = renderToStaticMarkup(createElement(GameMainPage, props))
    assert.match(settlementScreen, /1월 투자 정산/)
    assert.doesNotMatch(settlementScreen, /다음 달 진행|게임 메뉴|id="game-content"|<dialog/)
    const tradingScreen = renderToStaticMarkup(createElement(GameMainPage, {
      ...props, initialGame: { ...initialGame, pendingSettlement: null },
    }))
    assert.match(tradingScreen, /id="game-content"/)
    assert.doesNotMatch(tradingScreen, /id="settlement-title"/)
    const failedConfirmation = renderToStaticMarkup(createElement(Page, {
      report, finished: true, busy: false, error: '확인 저장 실패', onConfirm: () => {},
    }))
    assert.match(failedConfirmation, /role="alert">확인 저장 실패/)
    assert.match(failedConfirmation, /확인 · 게임 종료 결과 보기/)
    const busyConfirmation = renderToStaticMarkup(createElement(Page, {
      report, finished: false, busy: true, error: '', onConfirm: () => {},
    }))
    assert.match(busyConfirmation, /disabled="">정산 확인 중…/)
  } finally {
    await server.close()
  }
})

test('원 단위 반올림은 계산값을 바꾸지 않고 손익에 음수 0을 표시하지 않는다', () => {
  assert.equal(formatWon(1234.6), '₩ 1,235')
  assert.equal(formatSignedWon(-0.1), '+₩ 0')
  assert.equal(formatSignedWon(-0.5), '−₩ 1')
})

test('이벤트 도감은 미발견 카드를 가리고 뉴스와 별도 메뉴에서 공개한다', async () => {
  const server = await createServer({ server: { middlewareMode: true, hmr: false, ws: false }, appType: 'custom' })
  try {
    const modules = await Promise.all([
      server.ssrLoadModule('/src/components/Game-main/GameNavigation.tsx'),
      server.ssrLoadModule('/src/components/Game-main/NewsCard.tsx'),
      server.ssrLoadModule('/src/components/Game-main/EventsPanel.tsx'),
    ])
    const [Navigation, Card, EventsPanel] = modules.map((module) => module.default)
    let state = createGameMainState()
    const event = newsEvents[1]
    const renderCard = () => Card({ event, number: 2, discoveredMonth: state.game.discoveredEvents[event.id], onPreview: () => {} })
    const nav = Navigation({ section: state.ui.section, onSelect: (section: typeof state.ui.section) => {
      state = gameMainReducer(state, { type: 'selectSection', section })
    } })
    const newsButton = findElement(nav, (node) => node.type === 'button' && node.props.children === '뉴스')!
    newsButton.props.onClick!()
    assert.equal(state.ui.section, '뉴스')
    const eventsButton = findElement(nav, (node) => node.type === 'button' && node.props.children === '이벤트')!
    eventsButton.props.onClick!()
    assert.equal(state.ui.section, '이벤트')
    assert.match(renderToStaticMarkup(nav), /업적/)
    assert.doesNotMatch(renderToStaticMarkup(nav), /유저|aria-disabled/)

    let html = renderToStaticMarkup(createElement(EventsPanel, { game: state.game }))
    assert.equal((html.match(/class="news-card-back"/g) ?? []).length, eventCards.length)
    assert.doesNotMatch(html, /<img|범용 AI 상용화|외계 바이러스 확산/)
    assert.doesNotMatch(html, /다음 달 이벤트로 선택|발생 대기 중/)
    assert.doesNotMatch(html, /GALAXY NEWS FEED|은하 뉴스 기록/)
    const updated = { ...state.game, currentMonth: 2, discoveredEvents: { [event.id]: 2 } }
    state = gameMainReducer(state, { type: 'serverResult', game: updated, feedback: null })
    html = renderToStaticMarkup(renderCard())
    assert.match(html, /<img/)
    assert.match(html, /범용 AI 상용화/)
    assert.match(html, /2월에 기록/)
    assert.match(html, /카드 크게 보기/)
    assert.doesNotMatch(html, /\?\?\?/)
  } finally {
    await server.close()
  }
})

interface ElementProps {
  children?: ReactNode
  className?: string
  'aria-label'?: string
  disabled?: boolean
  onClick?: () => void
  onChange?: (event: { target: { value: string } }) => void
}

function findElement(node: ReactNode, predicate: (element: ReactElement<ElementProps>) => boolean): ReactElement<ElementProps> | undefined {
  if (Array.isArray(node)) {
    for (const child of node) {
      const result = findElement(child, predicate)
      if (result) return result
    }
  } else if (isValidElement<ElementProps>(node)) {
    if (predicate(node)) return node
    return findElement(node.props.children, predicate)
  }
}

test('React 화면의 버튼·입력·표·차트가 공통 게임 상태와 연결된다', async (context) => {
  const consoleError = context.mock.method(console, 'error')
  // 기존 Vite 변환기를 사용하므로 TSX 테스트용 라이브러리를 추가하지 않습니다.
  const server = await createServer({ server: { middlewareMode: true, hmr: false, ws: false }, appType: 'custom' })
  try {
    const modules = await Promise.all([
      server.ssrLoadModule('/src/pages/Game-main/GameMainPage.tsx'),
      server.ssrLoadModule('/src/components/Game-main/AssetList.tsx'),
      server.ssrLoadModule('/src/components/Game-main/AssetDetail.tsx'),
      server.ssrLoadModule('/src/components/Game-main/TradePanel.tsx'),
      server.ssrLoadModule('/src/components/Game-main/PortfolioPanel.tsx'),
      server.ssrLoadModule('/src/components/Game-main/GameHeader.tsx'),
    ])
    const [Page, AssetList, AssetDetail, TradePanel, PortfolioPanel, GameHeader] = modules.map((module) => module.default)
    let state = createGameMainState()
    context.beforeEach(() => { state = createGameMainState() })
    const dispatch = (action: GameMainAction) => { state = gameMainReducer(state, action) }
    const renderTradePanel = () => TradePanel({
      asset: state.game.assets.find((asset) => asset.id === state.ui.selectedAssetId),
      preview: getTradeEstimate(state.game, state.ui.selectedAssetId, state.ui.tradeSide, state.ui.quantityInput),
      side: state.ui.tradeSide,
      quantityInput: state.ui.quantityInput,
      quantityError: state.ui.quantityError,
      feedback: state.game.feedback,
      onSelectSide: (side: 'buy' | 'sell') => dispatch({ type: 'selectTradeSide', side }),
      onQuantityChange: (value: string) => dispatch({ type: 'setQuantity', value }),
      onConfirm: () => dispatch({ type: 'executeTrade' }),
    })
    const renderPortfolio = () => PortfolioPanel({
      holdings: getPortfolioHoldings(state.game), assets: state.game.assets,
      summary: getGameSummary(state.game), trades: state.game.trades, activeTab: state.ui.portfolioTab,
      onSelectTab: (tab: 'holdings' | 'history') => dispatch({ type: 'selectPortfolioTab', tab }),
      selectedAssetId: state.ui.selectedAssetId,
      onSelectAsset: (assetId: string) => dispatch({ type: 'selectAsset', assetId }),
    })
    const button = (tree: ReactNode, label: string) => {
      const element = findElement(tree, (node) => node.type === 'button' && (node.props['aria-label'] === label || node.props.children === label))
      assert.ok(element, `button: ${label}`)
      return element
    }

    await context.test('새 게임 시작은 12월 종료 화면에서 랭킹 제출 전부터 표시된다', () => {
      const renderGame = (game: typeof state.game) => renderToStaticMarkup(createElement(Page, {
        gameId: 'test-game', initialGame: game, onNewGame: async () => {},
      }))
      assert.doesNotMatch(renderGame(state.game), /새 게임 시작/)
      const finished = renderGame({ ...state.game, currentMonth: 12, status: 'FINISHED' })
      assert.match(finished, /랭킹에 등록/)
      assert.match(finished, /새 게임 시작/)
    })

    await context.test('초기 전체 화면은 현금과 빈 포트폴리오·실제 가격 기록 1개를 표시한다', () => {
      const html = renderToStaticMarkup(createElement(Page, { initialGame: state.game }))
      assert.match(html, /10,000,000/)
      assert.match(html, /아직 보유한 자산이 없습니다/)
      assert.match(html, /월 진행 후 가격 이력이 쌓입니다/)
      assert.equal((html.match(/class="chart-month-label"/g) ?? []).length, 2)
      assert.doesNotMatch(html, /NaN|Infinity|undefined/)
      assert.match(html, /현금 100.00%/)
      button(renderPortfolio(), '거래 내역').props.onClick!()
      assert.match(renderToStaticMarkup(renderPortfolio()), /아직 거래 내역이 없습니다/)
      button(renderPortfolio(), '내 포트폴리오').props.onClick!()
    })

    await context.test('실제 종목·카테고리 버튼이 선택과 필터를 변경한다', () => {
      const renderList = () => AssetList({
        assets: filterAssets(state.ui.category, state.game.assets), categories: assetCategories,
        selectedAssetId: state.ui.selectedAssetId, selectedCategory: state.ui.category,
        onSelectAsset: (assetId: string) => dispatch({ type: 'selectAsset', assetId }),
        onSelectCategory: (category: typeof state.ui.category) => dispatch({ type: 'selectCategory', category }),
      })
      button(renderList(), '바이오').props.onClick!()
      assert.equal(state.ui.selectedAssetId, 'nebula')
      const expectedBioIds = state.game.assets.filter((asset) => asset.category === '바이오').map((asset) => asset.id)
      assert.deepEqual(filterAssets(state.ui.category, state.game.assets).map((asset) => asset.id), expectedBioIds)
      const secondAsset = findElement(renderList(), (node) => node.type === 'button' && node.props.className === 'asset-row ')
      assert.ok(secondAsset)
      secondAsset.props.onClick!()
      assert.equal(state.ui.selectedAssetId, 'geno')
      button(renderList(), '전체').props.onClick!()
      dispatch({ type: 'selectAsset', assetId: 'cosmo' })
    })

    await context.test('입력·증감·비율 버튼과 매수 확인이 실제 거래를 수행한다', () => {
      const input = findElement(renderTradePanel(), (node) => node.type === 'input')!
      input.props.onChange!({ target: { value: '3' } })
      button(renderTradePanel(), '거래 수량 늘리기').props.onClick!()
      assert.equal(state.ui.quantityInput, '4')
      button(renderTradePanel(), '거래 수량 줄이기').props.onClick!()
      assert.equal(state.ui.quantityInput, '3')
      button(renderTradePanel(), '25%').props.onClick!()
      assert.equal(state.ui.quantityInput, '29')
      button(renderTradePanel(), '50%').props.onClick!()
      assert.equal(state.ui.quantityInput, '59')
      button(renderTradePanel(), '최대').props.onClick!()
      assert.equal(state.ui.quantityInput, '118')
      input.props.onChange!({ target: { value: '3' } })
      const confirm = findElement(renderTradePanel(), (node) => node.type === 'button' && node.props.className === 'trade-confirm-button ')!
      assert.equal(confirm.props.disabled, false)
      confirm.props.onClick!()
      assert.equal(state.game.positions.cosmo.quantity, 3)
      const html = renderToStaticMarkup(renderTradePanel())
      assert.match(html, /매수 완료/)
      assert.match(html, /role="status"/)
    })

    await context.test('포트폴리오·거래 내역 버튼은 현재 보유분과 체결 기록을 전환한다', () => {
      dispatch({ type: 'setQuantity', value: '3' })
      dispatch({ type: 'executeTrade' })
      assert.match(renderToStaticMarkup(renderPortfolio()), /252,600/)
      button(renderPortfolio(), '거래 내역').props.onClick!()
      const html = renderToStaticMarkup(renderPortfolio())
      assert.match(html, /거래 내역 표/)
      assert.match(html, /252,600/)
      assert.match(html, /1개월/)
      button(renderPortfolio(), '내 포트폴리오').props.onClick!()
      assert.equal(state.ui.portfolioTab, 'holdings')
    })

    await context.test('포트폴리오 종목 버튼은 거래 없이 선택 종목과 카테고리를 갱신한다', () => {
      dispatch({ type: 'setQuantity', value: '3' })
      dispatch({ type: 'executeTrade' })
      const previousCash = state.game.cash
      const previousPositions = state.game.positions
      const previousTrades = state.game.trades
      dispatch({ type: 'selectCategory', category: '바이오' })
      assert.notEqual(state.ui.selectedAssetId, 'cosmo')
      dispatch({ type: 'setQuantity', value: '5' })
      button(renderPortfolio(), '코스모 에너지 상세 보기').props.onClick!()
      assert.equal(state.ui.selectedAssetId, 'cosmo')
      assert.equal(state.ui.category, '전체')
      assert.equal(state.ui.quantityInput, '1')
      assert.equal(state.game.cash, previousCash)
      assert.equal(state.game.positions, previousPositions)
      assert.equal(state.game.trades, previousTrades)
      const html = renderToStaticMarkup(renderPortfolio())
      assert.match(html, /aria-label="코스모 에너지 상세 보기" aria-pressed="true"/)
    })

    await context.test('월 진행·차트 기간 버튼과 마지막 달 차단이 렌더링에 반영된다', () => {
      const renderHeader = () => GameHeader({
        summary: getGameSummary(state.game),
        onAdvanceMonth: () => {
          const update = createMockMarketUpdate(state.game)
          if (update) dispatch({ type: 'advanceMonth', update })
        },
      })
      for (let month = 2; month <= 7; month++) button(renderHeader(), '다음 달 진행').props.onClick!()
      const renderDetail = () => AssetDetail({
        asset: state.game.assets[0], detail: assetDetails.cosmo,
        holding: getPortfolioHoldings(state.game)[0],
        history: selectPriceHistory(state.game.histories.cosmo, state.ui.chartPeriod), period: state.ui.chartPeriod,
        onSelectPeriod: (period: typeof state.ui.chartPeriod) => dispatch({ type: 'selectPeriod', period }),
        onStartDanta: () => {}, dantaUsesMonth: state.game.dantaUsesMonth ?? 0,
      })
      button(renderDetail(), '3개월').props.onClick!()
      let html = renderToStaticMarkup(renderDetail())
      assert.equal((html.match(/class="chart-month-label"/g) ?? []).length, 3)
      button(renderDetail(), '6개월').props.onClick!()
      html = renderToStaticMarkup(renderDetail())
      assert.equal((html.match(/class="chart-month-label"/g) ?? []).length, 6)
      button(renderDetail(), '전체').props.onClick!()
      assert.equal((renderToStaticMarkup(renderDetail()).match(/class="chart-month-label"/g) ?? []).length, 7)
      while (state.game.currentMonth < 12) button(renderHeader(), '다음 달 진행').props.onClick!()
      assert.equal(button(renderHeader(), '12개월 진행 완료').props.disabled, true)
      assert.doesNotMatch(renderToStaticMarkup(renderDetail()), /NaN|Infinity|undefined/)
    })

    await context.test('매도 탭·실패 메시지·전량 매도와 빈 보유 화면이 연결된다', () => {
      dispatch({ type: 'setQuantity', value: '3' })
      dispatch({ type: 'executeTrade' })
      button(renderTradePanel(), '매도').props.onClick!()
      dispatch({ type: 'setQuantity', value: '4' })
      let confirm = findElement(renderTradePanel(), (node) => node.type === 'button' && node.props.className === 'trade-confirm-button is-sell')!
      confirm.props.onClick!()
      assert.match(renderToStaticMarkup(renderTradePanel()), /보유 수량이 부족/)
      assert.match(renderToStaticMarkup(renderTradePanel()), /role="alert"/)
      dispatch({ type: 'setQuantity', value: '3' })
      confirm = findElement(renderTradePanel(), (node) => node.type === 'button' && node.props.className === 'trade-confirm-button is-sell')!
      confirm.props.onClick!()
      assert.equal(state.game.positions.cosmo?.quantity ?? 0, 0)
      assert.match(renderToStaticMarkup(renderPortfolio()), /아직 보유한 자산이 없습니다/)
    })
    assert.equal(consoleError.mock.calls.length, 0, 'React 렌더링 경고가 없어야 합니다.')
  } finally {
    await server.close()
  }
})
