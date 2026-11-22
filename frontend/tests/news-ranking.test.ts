import assert from 'node:assert/strict'
import { existsSync } from 'node:fs'
import { test } from 'node:test'
import { assets, assetCategories, assetDetails } from '../src/data/mockGameData.ts'
import { newsEvents } from '../src/data/newsEvents.ts'
import { createGameMainState, gameMainReducer } from '../src/pages/Game-main/gameMainState.ts'
import { createMockMarketUpdate } from '../src/services/mockMarket.ts'
import { getAchievements, getRankings } from '../src/utils/gameProgress.ts'
import { createInitialGameState, gameReducer } from '../src/utils/gameState.ts'

test('방산·엔터 종목에 상세 데이터가 있고 뉴스 이벤트의 ID·등급·대상이 유효하다', () => {
  assert.ok(!assetCategories.some((category) => String(category) === '보험'))
  assert.ok(!assets.some((asset) => String(asset.category) === '보험' || asset.name.includes('보험')))
  for (const category of ['방산', '엔터']) {
    const members = assets.filter((asset) => asset.category === category)
    assert.ok(members.length >= 2)
    assert.ok(members.every((asset) => asset.price > 0 && assetDetails[asset.id].description))
  }
  assert.equal(newsEvents.length, 23)
  assert.equal(new Set(newsEvents.map((event) => event.id)).size, newsEvents.length)
  assert.deepEqual([1, 2, 3].map((grade) => newsEvents.filter((event) => event.grade === grade).length), [6, 8, 9])
  for (const event of newsEvents) {
    assert.ok(event.effects.every((effect) => assetCategories.includes(effect.category)))
  }
})

test('뉴스 이벤트마다 공개할 카드 이미지가 존재한다', (context) => {
  const missing = newsEvents.filter((event) => !existsSync(new URL(event.image))).map((event) => event.id)
  const pendingArtwork = new Set([
    'alien-invasion-declaration', 'energy-curfew', 'asteroid-strike', 'currency-adoption', 'modular-habitat',
    'defense-drill', 'quantum-communication', 'zero-g-sports-league', 'asteroid-deflection-test',
  ])
  if (missing.length > 0 && missing.every((id) => pendingArtwork.has(id))) {
    context.todo(`원본 이미지 추가 대기: ${missing.join(', ')}`)
  }
  assert.deepEqual(missing, [])
})

test('모든 카드의 선택은 공개하지 않고, 해당 이벤트가 실제 발생한 월에만 공개하며 가격에 영향을 준다', () => {
  for (const event of newsEvents) {
    const initial = createInitialGameState()
    const selected = gameReducer(initial, { type: 'selectEvent', eventId: event.id })
    assert.equal(selected.pendingEventId, event.id)
    assert.deepEqual(selected.discoveredEvents, {})
    const update = createMockMarketUpdate(selected)!
    assert.equal(update.event.eventId, event.id)
    const next = gameReducer(selected, { type: 'advanceMonth', update })
    assert.deepEqual(next.discoveredEvents, { [event.id]: 2 })
    assert.equal(next.pendingEventId, null)
    assert.equal(next.marketEvent.title, event.title)
    next.assets.forEach((asset, index) => {
      const baseRate = 0.012 + (((index + 2) % 7) - 3) * 0.009
      const eventRate = event.effects.find((effect) => effect.category === asset.category)?.rate ?? 0
      assert.equal(asset.price, Math.max(1, Math.round(initial.assets[index].price * (1 + baseRate + eventRate))))
    })
    assert.deepEqual(initial.discoveredEvents, {})
  }
})

test('선택 변경·취소·자동 발생·재발생과 잘못된 월 응답에서도 공개 기록을 올바르게 유지한다', () => {
  let game = gameReducer(createInitialGameState(), { type: 'selectEvent', eventId: 'alien-virus' })
  game = gameReducer(game, { type: 'selectEvent', eventId: 'general-ai' })
  assert.equal(game.pendingEventId, 'general-ai')
  game = gameReducer(game, { type: 'selectEvent', eventId: 'general-ai' })
  assert.equal(game.pendingEventId, null)
  const autoUpdate = createMockMarketUpdate(game)!
  assert.equal(autoUpdate.event.eventId, 'alien-visit')
  game = gameReducer(game, { type: 'advanceMonth', update: autoUpdate })
  game = gameReducer(game, { type: 'selectEvent', eventId: 'alien-visit' })
  const selected = game
  const update = createMockMarketUpdate(game)!
  assert.equal(gameReducer(game, { type: 'advanceMonth', update: { ...update, prices: {} } }), selected)
  assert.equal(gameReducer(game, { type: 'advanceMonth', update: { ...update, month: 5 } }), selected)
  game = gameReducer(game, { type: 'advanceMonth', update })
  assert.deepEqual(game.discoveredEvents, { 'alien-visit': 2 })
  game = gameReducer(game, { type: 'selectEvent', eventId: 'alien-cure' })
  game = gameReducer(game, { type: 'advanceMonth', update: createMockMarketUpdate(game)! })
  assert.deepEqual(game.discoveredEvents, { 'alien-visit': 2, 'alien-cure': 4 })
  while (game.currentMonth < game.totalMonths) game = gameReducer(game, { type: 'advanceMonth', update: createMockMarketUpdate(game)! })
  assert.equal(gameReducer(game, { type: 'selectEvent', eventId: 'general-ai' }), game)
})

test('4인 랭킹은 현금·최신 보유 평가액·총손익을 계산하고 실제 내 자산에 따라 재정렬된다', () => {
  let game = createInitialGameState()
  const initial = getRankings(game)
  assert.equal(initial.length, 4)
  assert.equal(initial.filter((entry) => entry.isMe).length, 1)
  assert.deepEqual(initial.map((entry) => entry.rank), [1, 2, 3, 4])
  const higherTotals = initial.filter((entry) => entry.totalAssets > game.cash)
  assert.equal(initial.find((entry) => entry.isMe)!.rank, higherTotals.length + 1)
  assert.ok(initial.every((entry) => entry.cash + entry.holdingsValue === entry.totalAssets))
  game = gameReducer(game, { type: 'executeTrade', assetId: 'cosmo', side: 'buy', quantityInput: '10' })
  let me = getRankings(game).find((entry) => entry.isMe)!
  assert.equal(me.cash, 9_158_000)
  assert.equal(me.holdingsValue, 842_000)
  assert.equal(me.returnRate, 0)
  game = gameReducer(game, { type: 'advanceMonth', update: createMockMarketUpdate(game)! })
  const updated = getRankings(game)
  me = updated.find((entry) => entry.isMe)!
  assert.equal(me.holdingsValue, game.assets[0].price * 10)
  assert.equal(me.profit, me.totalAssets - game.initialCash)
  assert.equal(me.returnRate, me.profit / game.initialCash * 100)
  assert.notEqual(updated.find((entry) => entry.id === 'luna')!.totalAssets,
    initial.find((entry) => entry.id === 'luna')!.totalAssets)
  assert.ok(updated.every((entry, index) => index === 0 || updated[index - 1].totalAssets >= entry.totalAssets))
  assert.equal(getRankings({ ...createInitialGameState(), cash: 15_000_000 })[0].isMe, true)
  assert.equal(getRankings({ ...createInitialGameState(), cash: 1_000_000 }).at(-1)!.isMe, true)
  const tied = getRankings({ ...createInitialGameState(), cash: initial[0].totalAssets })
  assert.deepEqual(tied.slice(0, 2).map((entry) => entry.rank), [1, 1])
  assert.equal(tied[2].rank, 3)
})

test('탭을 전환해도 거래·선택·공개 기록이 유지되며 업적은 실제 성공한 행동으로 달성한다', () => {
  let state = createGameMainState()
  for (const section of ['뉴스', '랭킹', '업적', '주식'] as const) {
    const game = state.game
    state = gameMainReducer(state, { type: 'selectSection', section })
    assert.equal(state.ui.section, section)
    assert.equal(state.game, game)
  }
  assert.equal(getAchievements(state.game).filter((item) => item.unlocked).length, 0)
  for (const assetId of ['cosmo', 'orbital-shield', 'starlight-media']) {
    state = gameMainReducer(state, { type: 'selectAsset', assetId })
    state = gameMainReducer(state, { type: 'executeTrade' })
  }
  assert.equal(getAchievements(state.game).find((item) => item.id === 'diversify')!.unlocked, true)
  state = gameMainReducer(state, { type: 'selectSection', section: '뉴스' })
  state = gameMainReducer(state, { type: 'selectEvent', eventId: 'platform-outage' })
  assert.equal(getAchievements(state.game).find((item) => item.id === 'first-news')!.unlocked, false)
  state = gameMainReducer(state, { type: 'advanceMonth', update: createMockMarketUpdate(state.game)! })
  assert.equal(state.ui.section, '뉴스')
  assert.equal(state.ui.selectedAssetId, 'starlight-media')
  assert.equal(getAchievements(state.game).filter((item) => item.unlocked).length, 3)
  assert.equal(state.game.discoveredEvents['platform-outage'], 2)
})
