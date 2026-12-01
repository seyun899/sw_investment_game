import assert from 'node:assert/strict'
import { test } from 'node:test'
import { createElement } from 'react'
import { renderToStaticMarkup } from 'react-dom/server'
import { createServer } from 'vite'
import type { AugmentOption } from '../src/types/game.ts'
import { getAugmentPresentation } from '../src/utils/augmentPresentation.ts'
import { createInitialGameState } from '../src/utils/gameState.ts'
import { newsEvents } from '../src/data/newsEvents.ts'
import { questEvents } from '../src/data/questEvents.ts'

const options: AugmentOption[] = [
  { id: 'space', title: '성간 항로 개척 증강', description: '선택한 달부터 2회 결산 시 외계 교류 카테고리 변동률 +2.5%p',
    effectType: 'CATEGORY_RATE_BONUS', targetCategory: '외계 교류', value: 0.025, durationMonths: 2 },
  { id: 'tech', title: 'AI·통신 과열 증강', description: '선택한 달부터 2회 결산 시 기술 카테고리 변동률 +2.0%p',
    effectType: 'CATEGORY_RATE_BONUS', targetCategory: '기술', value: 0.02, durationMonths: 2 },
  { id: 'cash', title: '긴급 유동성 수혈', description: '즉시 현금 500,000원 지급',
    effectType: 'CASH_BONUS', targetCategory: null, value: 500000, durationMonths: 0 },
]

test('퀘스트 이벤트도 같은 세 선택지에서 이미지·효과와 증강 위 퀘스트 표시를 제공한다', async () => {
  const server = await createServer({ server: { middlewareMode: true, hmr: false, ws: false }, appType: 'custom' })
  try {
    const { default: Dialog, AugmentOptionCard } = await server.ssrLoadModule('/src/components/Game-main/AugmentChoiceDialog.tsx')
    const { default: Archive } = await server.ssrLoadModule('/src/components/Game-main/EventsPanel.tsx')
    const { default: Banner } = await server.ssrLoadModule('/src/components/Game-main/NewsBanner.tsx')
    const cards: AugmentOption[] = [...newsEvents.slice(0, 2), questEvents[0]].map(event => ({
      id: event.id, title: event.title, description: event.description, effectType: 'NORMAL_EVENT', targetCategory: null,
      value: 0, durationMonths: 1, normalEvent: event,
    }))
    const html = renderToStaticMarkup(createElement(Dialog, { month: 7, augments: cards, busy: false, blocked: false,
      notice: '', onConfirm: () => {}, onRefresh: () => {} }))
    assert.equal((html.match(/class="augment-option normal-event-option/g) ?? []).length, 3)
    assert.equal((html.match(/class="quest-augment-label"/g) ?? []).length, 1)
    assert.ok(html.indexOf('>퀘스트</span>') < html.indexOf('>1등급 · 이벤트 증강</span>'))
    assert.match(html, /quest_stellar-investment-invitation\.png/)
    assert.match(html, /성간 투자 프로젝트 초청/)
    assert.match(html, /\+12%/)
    assert.match(html, /\+500,000원/)
    assert.match(html, /이번 턴 결산 1회 적용/)
    let chosen: string | undefined
    AugmentOptionCard({ augment: cards[2], index: 2, selected: false, disabled: false, idPrefix: 'quest',
      onChoose: (id: string) => { chosen = id } }).props.onClick()
    assert.equal(chosen, 'q01')
    const game = { ...createInitialGameState(), discoveredEvents: { q01: 7 } }
    const archive = renderToStaticMarkup(createElement(Archive, { game }))
    assert.match(archive, /quest_stellar-investment-invitation\.png/)
    assert.match(archive, /7월에 기록/)
    assert.match(archive, /퀘스트/)
    const banner = renderToStaticMarkup(createElement(Banner, { event: { eventId: 'q01', title: questEvents[0].title,
      description: questEvents[0].description, countdown: '7개월' } }))
    assert.match(banner, /퀘스트 이벤트/)
    assert.match(banner, /quest_stellar-investment-invitation\.png/)
    assert.match(banner, /500,000원/)
  } finally { await server.close() }
})

test('증강 표시값은 서버 효과를 유지하며 비율·현금·지속 기간을 구분한다', () => {
  assert.equal(getAugmentPresentation(options[0]).value, '+2.5')
  assert.equal(getAugmentPresentation(options[0]).unit, '%p')
  assert.equal(getAugmentPresentation(options[0]).duration, '2회 결산 동안')
  assert.equal(getAugmentPresentation(options[2]).value, '+500,000')
  assert.equal(getAugmentPresentation(options[2]).unit, '원')
  assert.equal(getAugmentPresentation(options[2]).duration, '선택 즉시 적용')
  assert.deepEqual(options.map(option => option.value), [0.025, 0.02, 500000])
})

test('선택 화면은 세 장을 비교하고 확정하기 전까지 서버 선택을 실행하지 않는다', async () => {
  const server = await createServer({ server: { middlewareMode: true, hmr: false }, appType: 'custom' })
  try {
    const { default: Dialog, AugmentOptionCard } = await server.ssrLoadModule('/src/components/Game-main/AugmentChoiceDialog.tsx')
    const confirmed: string[] = []
    const html = renderToStaticMarkup(createElement(Dialog, { month: 9, augments: options, busy: false, blocked: false,
      notice: '', onConfirm: (id: string) => confirmed.push(id), onRefresh: () => {} }))
    assert.match(html, /<dialog[^>]*aria-labelledby/)
    assert.equal((html.match(/class="augment-option /g) ?? []).length, 3)
    assert.match(html, /9월 투자/)
    assert.match(html, /선택 확정/)
    assert.match(html, /class="augment-confirm-selection"[^>]*disabled/)
    assert.match(html, /500,000/)
    let preview: string | undefined
    const card = AugmentOptionCard({ augment: options[0], index: 0, selected: false, disabled: false,
      onChoose: (id: string) => { preview = id }, idPrefix: 'test' })
    card.props.onClick()
    assert.equal(preview, 'space')
    assert.deepEqual(confirmed, [])
    const selected = renderToStaticMarkup(createElement(AugmentOptionCard, { augment: options[0], index: 0,
      selected: true, disabled: false, onChoose: () => {}, idPrefix: 'selected' }))
    assert.match(selected, /aria-pressed="true"/)
    assert.match(selected, /선택됨/)
    const blocked = renderToStaticMarkup(createElement(Dialog, { month: 9, augments: options, busy: false, blocked: true,
      notice: '저장된 상태를 확인해 주세요.', onConfirm: () => {}, onRefresh: () => {} }))
    assert.match(blocked, /role="alert"/)
    assert.match(blocked, /저장된 게임 다시 불러오기/)
  } finally { await server.close() }
})

test('미확인 특수 이벤트를 모두 확인한 뒤 증강 선택 화면을 표시한다', async () => {
  const server = await createServer({ server: { middlewareMode: true, hmr: false }, appType: 'custom' })
  const previousWindow = Object.getOwnPropertyDescriptor(globalThis, 'window')
  try {
    const { default: Notifications } = await server.ssrLoadModule('/src/components/Game-main/TurnNotifications.tsx')
    const game = createInitialGameState()
    game.eventChain.chains = [{ id: 'event', title: '발생한 사건', description: '이미 적용된 사건', requiredNewsIds: [], discoveredCount: 0,
      occurrence: { eventId: 'event', month: 1, newsIds: [], effects: [], cashDelta: 0, extraMonthsSkipped: 0, priceChanges: [] } }]
    const render = () => renderToStaticMarkup(createElement(Notifications, { game, gameId: 'sequencing' }, createElement('span', null, 'AUGMENT_CHOICES')))
    Object.defineProperty(globalThis, 'window', { configurable: true, value: { localStorage: { getItem: () => null } } })
    assert.doesNotMatch(render(), /AUGMENT_CHOICES/)
    Object.defineProperty(globalThis, 'window', { configurable: true, value: { localStorage: { getItem: () => JSON.stringify({ events: ['event'], news: [] }) } } })
    assert.match(render(), /AUGMENT_CHOICES/)
  } finally {
    if (previousWindow) Object.defineProperty(globalThis, 'window', previousWindow)
    else Reflect.deleteProperty(globalThis, 'window')
    await server.close()
  }
})

test('일반 이벤트 선택 카드는 도감과 같은 이미지에 서버가 제공한 모든 산업 효과를 표시한다', async () => {
  const server = await createServer({ server: { middlewareMode: true, hmr: false, ws: false }, appType: 'custom' })
  try {
    const { default: Dialog, AugmentOptionCard } = await server.ssrLoadModule('/src/components/Game-main/AugmentChoiceDialog.tsx')
    const normalOptions: AugmentOption[] = newsEvents.slice(0, 3).map(event => ({
      id: event.id, title: event.title, description: event.description, effectType: 'NORMAL_EVENT',
      targetCategory: null, value: 0, durationMonths: 1,
      normalEvent: { ...event, effects: event.effects.map(effect => ({ ...effect, rate: effect.category === '기술' ? 0.07 : effect.rate })) },
    }))
    const html = renderToStaticMarkup(createElement(Dialog, { month: 2, augments: normalOptions, busy: false, blocked: false,
      notice: '', onConfirm: () => {}, onRefresh: () => {} }))
    assert.equal((html.match(/normal-event-option/g) ?? []).length, 3)
    assert.equal((html.match(/<img /g) ?? []).length, 3)
    assert.match(html, /일반 이벤트를 선택하세요/)
    assert.match(html, /외계 사절단 공식 방문/)
    assert.match(html, /\+7%/)
    assert.match(html, /-7.5%/)
    assert.match(html, /이번 턴 결산 1회 적용/)
    assert.doesNotMatch(html, /변동률 보너스|AI·통신 과열 증강|>0<\/strong>/)
    let selected: string | undefined
    const card = AugmentOptionCard({ augment: normalOptions[0], index: 0, selected: false, disabled: false,
      onChoose: (id: string) => { selected = id }, idPrefix: 'normal' })
    card.props.onClick()
    assert.equal(selected, normalOptions[0].normalEvent!.id)
  } finally { await server.close() }
})
