import assert from 'node:assert/strict'
import { test } from 'node:test'
import { createElement, isValidElement } from 'react'
import type { ReactElement, ReactNode } from 'react'
import { renderToStaticMarkup } from 'react-dom/server'
import { createServer } from 'vite'
import type { EventChainState } from '../src/types/game.ts'
import { advanceGameMonth, getGameSession, selectGameAugment } from '../src/services/games.ts'
import { emptyEventChain, getChainConnections, getNewsRelations, readAcknowledgements, readEventChain } from '../src/utils/eventChain.ts'
import { createInitialGameState } from '../src/utils/gameState.ts'
import { createGameMainState, gameMainReducer } from '../src/pages/Game-main/gameMainState.ts'
import { validateTrade } from '../src/utils/gameTransactions.ts'
import type { ChainSelection } from '../src/pages/Game-main/gameUi.ts'

const id = '11111111-2222-4333-8444-555555555555'
const hidden: EventChainState = {
  news: ['a', 'b', 'c'].map(id => ({ id, title: null, description: null, discoveredMonth: null })),
  chains: [
    { id: 'x', title: null, description: null, requiredNewsIds: ['a', 'b', 'c'], discoveredCount: 0, occurrence: null },
    { id: 'y', title: null, description: null, requiredNewsIds: ['b', 'c'], discoveredCount: 0, occurrence: null },
  ], surpriseHistory: [], lastTransition: null,
}
function completed(): EventChainState {
  return {
    ...structuredClone(hidden),
    news: hidden.news.map(news => ({ ...news, title: `공개 소식 ${news.id}`, description: '정보 설명', discoveredMonth: 1 })),
    chains: hidden.chains.map(chain => ({ ...chain, title: `발생 사건 ${chain.id}`, description: '사건 설명', discoveredCount: chain.requiredNewsIds.length,
      occurrence: { eventId: chain.id, month: 1, newsIds: chain.requiredNewsIds, effects: [{ category: '전체', rate: -0.06 }],
        cashDelta: 100, extraMonthsSkipped: chain.id === 'x' ? 1 : 0, priceChanges: [{ assetId: '1', before: 100, after: 94 }] } })),
    lastTransition: { fromMonth: 1, toMonth: 3, extraMonthsSkipped: 1 },
  }
}
function response(eventChain: EventChainState | undefined, currentMonth = 3) {
  return { gameId: id, currentMonth, totalMonths: 12, initialCash: 10000, cash: 10000, status: 'PLAYING',
    assets: [{ id: '1', name: '테스트', symbol: 'TEST', category: '기술', price: 100, changeRate: 0 }],
    positions: {}, histories: { '1': Array.from({ length: currentMonth }, (_, index) => ({ month: index + 1, price: 100 })) },
    trades: [], eventHistory: [], portfolio: { holdings: [] }, marketEvent: { title: '시장', description: '', countdown: `${currentMonth}월`, eventId: null },
    pendingAugments: [], activeAugments: [], eventChain }
}

test('관계는 서버 데이터에서 파생하며 공통 뉴스 하나에서 여러 사건으로 연결한다', () => {
  assert.deepEqual(readEventChain(undefined, 1), emptyEventChain())
  assert.equal(getChainConnections({ eventChain: hidden }).filter(edge => edge.newsId === 'b').length, 2)
  assert.equal(readEventChain(hidden, 1).news.filter(news => news.discoveredMonth !== null).length, 0)
  const revealed = completed()
  assert.equal(readEventChain(revealed, 3), revealed)
  assert.throws(() => readEventChain({ ...hidden, news: [{ ...hidden.news[0], title: '숨긴 정보 유출' }, ...hidden.news.slice(1)] }, 1))
  assert.throws(() => readEventChain({ ...revealed, chains: [{ ...revealed.chains[0], discoveredCount: 1 }] }, 3))
  assert.throws(() => readEventChain({ ...hidden, news: [...hidden.news, hidden.news[0]] }, 1))
})

test('강제 월 경과는 서버 전이 기록과 실제 사건 기록이 일치해야 허용한다', async context => {
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(response(completed())))
  const session = await advanceGameMonth(id, 1)
  assert.equal(session.game.currentMonth, 3)
  assert.equal(session.game.eventChain.chains.filter(chain => chain.occurrence).length, 2)
  fetch.mock.mockImplementation(async () => Response.json(response({ ...completed(), lastTransition: null })))
  await assert.rejects(advanceGameMonth(id, 1), /진행된 월/)
  const invalid = completed()
  invalid.chains[0].occurrence!.extraMonthsSkipped = 0
  fetch.mock.mockImplementation(async () => Response.json(response(invalid)))
  await assert.rejects(advanceGameMonth(id, 1), /특수 이벤트 응답/)
  assert.equal(fetch.mock.callCount(), 3)
})

test('증강 선택은 별도 API를 호출하고 같은 월을 유지하며 조회로 재추첨하지 않는다', async context => {
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(response(hidden, 2)))
  const selected = await selectGameAugment(id, 2, 'aug-test')
  assert.equal(selected.game.currentMonth, 2)
  const [url, options] = fetch.mock.calls[0].arguments as unknown as [string, RequestInit]
  assert.equal(url, `/api/games/${id}/augments/select`)
  assert.deepEqual(JSON.parse(String(options.body)), { currentMonth: 2, selectedAugmentId: 'aug-test' })
  const loaded = await getGameSession(id)
  assert.deepEqual(loaded.game.eventChain, selected.game.eventChain)
  fetch.mock.mockImplementation(async () => Response.json(response(hidden, 3)))
  await assert.rejects(selectGameAugment(id, 2, 'aug-test'), /증강 선택 결과/)
})

test('거래·화면 전환·서버 복원에서 뉴스 기록을 유지하고 증강 대기 중 거래를 막는다', () => {
  const game = { ...createInitialGameState(), eventChain: completed() }
  let state = createGameMainState(game)
  state = gameMainReducer(state, { type: 'selectSection', section: '특수 이벤트' })
  assert.equal(state.ui.section, '특수 이벤트')
  assert.equal(state.game.eventChain, game.eventChain)
  const waiting = { ...game, pendingAugments: [{ id: 'a', title: '', description: '', effectType: 'CASH_BONUS' as const, value: 1, targetCategory: null, durationMonths: 0 }] }
  assert.equal(validateTrade(waiting, waiting.assets[0].id, 'buy', '1').ok, false)
  state = gameMainReducer(state, { type: 'serverResult', game, feedback: null })
  assert.equal(state.game.eventChain.chains[0].occurrence?.extraMonthsSkipped, 1)
})

test('연출 확인 기록은 게임별로 복원하고 잘못된 저장 데이터와 저장 불가 상태를 허용한다', () => {
  const stored = { events: ['x'], news: ['a'] }
  assert.deepEqual(readAcknowledgements({ getItem: key => key === `galaxy-events:${id}` ? JSON.stringify(stored) : null }, id), stored)
  assert.deepEqual(readAcknowledgements({ getItem: () => '{' }, id), { events: [], news: [] })
  assert.deepEqual(readAcknowledgements({ getItem: () => { throw new Error('blocked') } }, id), { events: [], news: [] })
  assert.deepEqual(readAcknowledgements(undefined, id), { events: [], news: [] })
})

test('실제 관계도는 공통 뉴스 노드 하나와 복수 연결선을 렌더링하고 미발견 정보를 숨긴다', async () => {
  const server = await createServer({ server: { middlewareMode: true, hmr: false, ws: false }, appType: 'custom' })
  try {
    const { default: Panel } = await server.ssrLoadModule('/src/components/Game-main/NewsConnectionsPanel.tsx')
    const { default: Archive } = await server.ssrLoadModule('/src/components/Game-main/TriggerNewsArchive.tsx')
    const { default: Details } = await server.ssrLoadModule('/src/components/Game-main/SpecialEventDetails.tsx')
    let game = { ...createInitialGameState(), eventChain: hidden }
    let html = renderToStaticMarkup(createElement(Panel, { game }))
    assert.equal((html.match(/data-news-node="b"/g) ?? []).length, 1)
    assert.equal((html.match(/data-news-id="b"/g) ?? []).length, 2)
    assert.match(html, /\?\?\?/)
    assert.match(html, /뉴스 조건 0\/3/)
    assert.doesNotMatch(html, /공개 소식|발생 사건|영향 카테고리|[123]등급/)
    game = { ...game, eventChain: completed() }
    html = renderToStaticMarkup(createElement(Panel, { game }))
    assert.match(html, /공개 소식 b/)
    assert.match(html, /발생 사건 x/)
    assert.match(html, /is-complete/)
    html = renderToStaticMarkup(createElement(Archive, { game }))
    assert.match(html, /최근 발견순/)
    assert.doesNotMatch(html, /등급|영향 카테고리/)
    html = renderToStaticMarkup(createElement(Details, { chain: game.eventChain.chains[0], news: game.eventChain.news }))
    assert.match(html, /-6%/)
    assert.match(html, /1개월/)
    assert.match(html, /100 → 94원/)
  } finally { await server.close() }
})

test('뉴스는 발견한 소식의 본문을 바로 보여주고 이벤트 카드·미발견 정보와 분리한다', async () => {
  const server = await createServer({ server: { middlewareMode: true, hmr: false, ws: false }, appType: 'custom' })
  try {
    const { default: Archive } = await server.ssrLoadModule('/src/components/Game-main/TriggerNewsArchive.tsx')
    const { default: Notifications } = await server.ssrLoadModule('/src/components/Game-main/TurnNotifications.tsx')
    const eventChain = structuredClone(hidden)
    eventChain.news = [
      { id: 'a', title: '처음 도착한 소식', description: '첫 번째 소식의 전체 본문입니다.', discoveredMonth: 1 },
      { id: 'b', title: '최근 도착한 소식', description: '최근 소식의 전체 본문입니다.', discoveredMonth: 3 },
      { id: 'c', title: '미발견 제목', description: '미발견 본문', discoveredMonth: null },
    ]
    const game = { ...createInitialGameState(), eventChain }
    const html = renderToStaticMarkup(createElement(Archive, { game, onOpenConnections: () => {} }))
    assert.equal((html.match(/class="signal-news-card /g) ?? []).length, 2)
    assert.match(html, /<h3[^>]*>최근 도착한 소식<\/h3>/)
    assert.match(html, /<p>최근 소식의 전체 본문입니다\.<\/p>/u)
    assert.ok(html.indexOf('최근 도착한 소식') < html.indexOf('처음 도착한 소식'))
    assert.match(html, /특수 이벤트 2개와 연결/)
    assert.match(html, /뉴스 관계도 전체 보기/)
    assert.doesNotMatch(html, /미발견 제목|미발견 본문|<details|news-card-back|돌발 이벤트 기록|이벤트 등급/)
    const notice = renderToStaticMarkup(createElement(Notifications, { game, gameId: id, onOpenNews: () => {} }))
    assert.match(notice, /뉴스 보기/)
    assert.doesNotMatch(notice, /최근 소식의 전체 본문|처음 도착한 소식|<details/)
    const empty = renderToStaticMarkup(createElement(Archive, { game: { ...game, eventChain: hidden } }))
    assert.match(empty, /아직 도착한 소식이 없습니다/)
    assert.doesNotMatch(empty, /signal-news-card /)
  } finally { await server.close() }
})

interface ClickableProps { children?: ReactNode; className?: string; onClick?: () => void }
function findButton(node: ReactNode, className: string): ReactElement<ClickableProps> | undefined {
  if (Array.isArray(node)) {
    for (const child of node) {
      const found = findButton(child, className)
      if (found) return found
    }
  } else if (isValidElement<ClickableProps>(node)) {
    if (node.type === 'button' && node.props.className === className) return node
    return findButton(node.props.children, className)
  }
}

test('뉴스 카드와 연결 사건에서 뉴스 탭 관계도의 해당 노드로 이동하고 게임 기록은 유지한다', async () => {
  const server = await createServer({ server: { middlewareMode: true, hmr: false, ws: false }, appType: 'custom' })
  try {
    const { default: Card } = await server.ssrLoadModule('/src/components/Game-main/SignalNewsCard.tsx')
    const { default: Panel } = await server.ssrLoadModule('/src/components/Game-main/NewsPanel.tsx')
    const game = { ...createInitialGameState(), eventChain: completed() }
    let state = createGameMainState(game)
    const open = (selection: ChainSelection | null) => { state = gameMainReducer(state, { type: 'openNewsConnections', selection }) }
    const news = game.eventChain.news[1]
    const card = Card({ news, number: 2, connections: getNewsRelations(game, news.id), latest: true,
      onOpenNews: () => open({ kind: 'news', id: news.id }), onOpenEvent: (id: string) => open({ kind: 'event', id }) })
    const newsLink = findButton(card, 'signal-card-open')
    assert.ok(newsLink)
    newsLink.props.onClick!()
    assert.equal(state.ui.section, '뉴스')
    assert.equal(state.ui.newsView, 'connections')
    assert.deepEqual(state.ui.newsSelection, { kind: 'news', id: 'b' })
    assert.equal(state.game, game)
    const render = () => renderToStaticMarkup(createElement(Panel, { game, view: state.ui.newsView, selection: state.ui.newsSelection,
      onSelectNode: open, onSelectView: () => {} }))
    let html = render()
    assert.match(html, /뉴스 관계도/)
    assert.match(html, /data-news-node="b"[^>]*class="signal-node is-found is-selected"/)
    assert.equal((html.match(/data-news-id="b"/g) ?? []).length, 2)
    assert.match(html, /<h3>공개 소식 b<\/h3>/)
    assert.doesNotMatch(html, /special-catalog-grid/)
    findButton(card, 'signal-relation-button')!.props.onClick!()
    assert.deepEqual(state.ui.newsSelection, { kind: 'event', id: 'x' })
    html = render()
    assert.match(html, /data-event-node="x"[^>]*class="special-node is-complete is-selected"/)
    state = gameMainReducer(state, { type: 'selectNewsView', view: 'feed' })
    assert.equal(state.ui.newsView, 'feed')
    assert.equal(state.game, game)
  } finally { await server.close() }
})

test('특수 이벤트는 사건별 카드 아래 필요 뉴스를 표시하고 미발견 제목과 미발생 효과를 숨긴다', async () => {
  const server = await createServer({ server: { middlewareMode: true, hmr: false, ws: false }, appType: 'custom' })
  try {
    const { default: Panel } = await server.ssrLoadModule('/src/components/Game-main/SpecialEventsPanel.tsx')
    const partial = structuredClone(hidden)
    partial.news[0] = { id: 'a', title: '발견한 소식 a', description: '설명', discoveredMonth: 1 }
    partial.chains[0].discoveredCount = 1
    partial.chains[1].title = '미발생 사건의 비밀 제목'
    partial.chains[1].description = '미발생 사건의 비밀 설명'
    const game = { ...createInitialGameState(), eventChain: partial }
    let html = renderToStaticMarkup(createElement(Panel, { game, onOpenNews: () => {} }))
    assert.equal((html.match(/class="special-catalog-card /g) ?? []).length, 2)
    assert.equal((html.match(/class="special-required-news"/g) ?? []).length, 5)
    assert.equal((html.match(/<strong>\?\?\?<\/strong>/g) ?? []).length, 4)
    assert.match(html, /발견한 소식 a/)
    assert.match(html, /뉴스 조건 1\/3/)
    assert.doesNotMatch(html, /미발생 사건의 비밀|사건과 적용 효과 보기|chain-lines|영향 카테고리/)
    const relations = getNewsRelations(game, 'b')
    assert.deepEqual(relations.map(item => item.label), ['미지의 사건 01', '미지의 사건 02'])
    const onlySecond = { eventChain: { ...partial, chains: [{ ...partial.chains[0], requiredNewsIds: ['a'] }, partial.chains[1]] } }
    assert.equal(getNewsRelations(onlySecond, 'b')[0].label, '미지의 사건 02')
    html = renderToStaticMarkup(createElement(Panel, { game: { ...game, eventChain: completed() }, onOpenNews: () => {} }))
    assert.match(html, /발생 사건 x/)
    assert.equal((html.match(/사건과 적용 효과 보기/g) ?? []).length, 2)
    assert.doesNotMatch(html, /<strong>\?\?\?<\/strong>/)
  } finally { await server.close() }
})
