import type { EventChainState, GameState, SpecialChain } from '../types/game.ts'

export const emptyEventChain = (): EventChainState => ({ news: [], chains: [], surpriseHistory: [], lastTransition: null })

export function readEventChain(value: EventChainState | undefined, currentMonth: number): EventChainState {
  if (value === undefined) return emptyEventChain()
  const fail = () => { throw new Error('뉴스 및 특수 이벤트 응답을 확인해 주세요.') }
  if (!value || !Array.isArray(value.news) || !Array.isArray(value.chains) || !Array.isArray(value.surpriseHistory)) return fail()
  const validMonth = (month: number) => Number.isInteger(month) && month >= 1 && month <= currentMonth
  const unique = (ids: string[]) => ids.every(id => typeof id === 'string' && id.length > 0) && new Set(ids).size === ids.length
  if (!unique(value.news.map(news => news.id)) || !unique(value.chains.map(chain => chain.id))) return fail()
  const known = new Set(value.news.map(news => news.id))
  const discovered = new Set(value.news.filter(news => news.discoveredMonth !== null).map(news => news.id))
  for (const news of value.news) {
    if (news.discoveredMonth === null) {
      if (news.title !== null || news.description !== null) return fail()
    } else if (!validMonth(news.discoveredMonth) || typeof news.title !== 'string' || typeof news.description !== 'string') return fail()
  }
  for (const chain of value.chains) {
    if (!Array.isArray(chain.requiredNewsIds) || chain.requiredNewsIds.length === 0 || !unique(chain.requiredNewsIds)
      || !chain.requiredNewsIds.every(id => known.has(id))
      || chain.discoveredCount !== chain.requiredNewsIds.filter(id => discovered.has(id)).length) return fail()
    const occurrence = chain.occurrence
    if (occurrence === null) {
      if (chain.title !== null || chain.description !== null) return fail()
    } else if (!occurrence || occurrence.eventId !== chain.id || !validMonth(occurrence.month)
      || typeof chain.title !== 'string' || typeof chain.description !== 'string'
      || !Array.isArray(occurrence.newsIds) || !unique(occurrence.newsIds)
      || occurrence.newsIds.length !== chain.requiredNewsIds.length || !occurrence.newsIds.every(id => chain.requiredNewsIds.includes(id) && discovered.has(id))
      || !Number.isSafeInteger(occurrence.cashDelta) || ![0, 1].includes(occurrence.extraMonthsSkipped)
      || !Array.isArray(occurrence.effects) || occurrence.effects.some(effect => typeof effect.category !== 'string' || !Number.isFinite(Number(effect.rate)))
      || !Array.isArray(occurrence.priceChanges) || occurrence.priceChanges.some(change => typeof change.assetId !== 'string'
        || !Number.isSafeInteger(change.before) || !Number.isSafeInteger(change.after) || change.before <= 0 || change.after <= 0)) return fail()
  }
  for (const surprise of value.surpriseHistory) {
    if (!validMonth(surprise.month) || typeof surprise.eventId !== 'string' || typeof surprise.title !== 'string'
      || typeof surprise.description !== 'string' || !Number.isSafeInteger(surprise.cashDelta) || !Number.isFinite(Number(surprise.rateDelta))) return fail()
  }
  const transition = value.lastTransition
  if (transition !== null && (!transition || !Number.isInteger(transition.fromMonth) || transition.fromMonth < 1
    || ![0, 1].includes(transition.extraMonthsSkipped) || transition.toMonth !== currentMonth
    || transition.toMonth !== transition.fromMonth + 1 + transition.extraMonthsSkipped
    || value.chains.reduce((sum, chain) => sum + (chain.occurrence?.month === transition.fromMonth ? chain.occurrence.extraMonthsSkipped : 0), 0) !== transition.extraMonthsSkipped)) return fail()
  return value
}

export function getChainConnections(game: Pick<GameState, 'eventChain'>) {
  return game.eventChain.chains.flatMap(chain => chain.requiredNewsIds.map(newsId => ({ newsId, eventId: chain.id })))
}

export function getSpecialEventLabel(chain: SpecialChain, number: number) {
  return chain.occurrence ? chain.title ?? `특수 이벤트 ${String(number).padStart(2, '0')}`
    : `미지의 사건 ${String(number).padStart(2, '0')}`
}

export function getNewsRelations(game: Pick<GameState, 'eventChain'>, newsId: string) {
  return game.eventChain.chains.map((chain, index) => ({ chain, number: index + 1, label: getSpecialEventLabel(chain, index + 1) }))
    .filter(({ chain }) => chain.requiredNewsIds.includes(newsId))
}

export interface EventAcknowledgements { events: string[]; news: string[] }

export function readAcknowledgements(storage: Pick<Storage, 'getItem'> | undefined, gameId: string): EventAcknowledgements {
  try {
    const value = JSON.parse(storage?.getItem(`galaxy-events:${gameId}`) ?? 'null')
    if (value && Array.isArray(value.events) && Array.isArray(value.news)
      && [...value.events, ...value.news].every(id => typeof id === 'string')) return value
  } catch { /* Storage may be unavailable in private mode. */ }
  return { events: [], news: [] }
}
