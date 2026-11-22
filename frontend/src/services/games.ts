import type { GameAsset, GameState, MarketEvent, NewsEventId } from '../types/game.ts'

type GameResponse = Pick<GameState, 'currentMonth' | 'totalMonths' | 'initialCash' | 'cash' | 'positions' | 'histories' | 'trades'> & {
  gameId: string
  status: 'PLAYING' | 'FINISHED'
  assets: Omit<GameAsset, 'trend'>[]
  marketEvent: Omit<MarketEvent, 'eventId'> & { eventId: NewsEventId | null }
  eventHistory: { month: number; eventId: NewsEventId }[]
  portfolio: NonNullable<GameState['portfolio']>
}

export function isGameId(value: unknown): value is string {
  return typeof value === 'string' && /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(value)
}

export class MissingGameError extends Error {}

export async function getGameSession(id?: string, signal?: AbortSignal) {
  if (id !== undefined && !isGameId(id)) throw new MissingGameError('게임 주소를 확인해 주세요.')
  const url = id === undefined ? '/api/games' : `/api/games/${id}`
  const response = await fetch(url, {
    method: id === undefined ? 'POST' : 'GET', headers: { Accept: 'application/json' }, signal,
    cache: 'no-store',
  })
  if (!response.ok) {
    const error = await response.json().catch(() => null)
    if (response.status === 404 && error?.code === 'GAME_NOT_FOUND') {
      throw new MissingGameError('저장된 게임을 찾을 수 없습니다.')
    }
    throw new Error(id === undefined ? '게임을 생성하지 못했습니다.' : '게임을 불러오지 못했습니다.')
  }
  const data: GameResponse = await response.json()
  if (!isGameId(data.gameId) || (id && data.gameId.toLowerCase() !== id.toLowerCase())
    || !Array.isArray(data.assets) || !Array.isArray(data.trades) || !Array.isArray(data.eventHistory)
    || !Array.isArray(data.portfolio?.holdings) || !Number.isSafeInteger(data.cash)
    || !Number.isInteger(data.currentMonth) || !data.marketEvent || !data.positions || !data.histories
    || !['PLAYING', 'FINISHED'].includes(data.status)) throw new Error('게임 응답을 확인해 주세요.')

  const discoveredEvents: GameState['discoveredEvents'] = {}
  for (const { eventId, month } of data.eventHistory) {
    discoveredEvents[eventId] = Math.min(discoveredEvents[eventId] ?? month, month)
  }
  const game: GameState = {
    currentMonth: data.currentMonth, totalMonths: data.totalMonths, initialCash: data.initialCash,
    cash: data.cash, status: data.status, positions: data.positions, trades: data.trades, histories: data.histories,
    assets: data.assets.map(asset => ({ ...asset, trend: data.histories[asset.id].map(point => point.price) })),
    portfolio: data.portfolio,
    marketEvent: { ...data.marketEvent, eventId: data.marketEvent.eventId ?? undefined },
    discoveredEvents, pendingEventId: null, feedback: null,
  }
  return { gameId: data.gameId, game }
}
