import { getAuthHeaders } from './auth.ts'
import { readEventChain } from '../utils/eventChain.ts'
import type {
  ActiveAugment,
  AugmentOption,
  DantaSession,
  GameAsset,
  GameState,
  MarketEvent,
  NewsEventId,
  TradeSide,
} from '../types/game.ts'

export interface GameSession {
  gameId: string
  game: GameState
}

type GameResponse = Pick<
  GameState,
  'currentMonth' | 'totalMonths' | 'initialCash' | 'cash' | 'positions' | 'histories' | 'trades'
> & {
  gameId: string
  status: 'PLAYING' | 'FINISHED'
  assets: Omit<GameAsset, 'trend'>[]
  marketEvent: Omit<MarketEvent, 'eventId'> & { eventId: NewsEventId | null }
  eventHistory: { month: number; eventId: NewsEventId }[]
  portfolio: NonNullable<GameState['portfolio']>
  dantaUsesMonth?: number
  dantaSession?: DantaSession | null
  quests?: GameState['quests']
  pendingAugments?: AugmentOption[]
  activeAugments?: ActiveAugment[]
  eventChain?: GameState['eventChain']
  canTrade?: boolean
  newsTriggerCount?: number
  pendingSettlement?: GameState['pendingSettlement']
}

export function isGameId(value: unknown): value is string {
  return typeof value === 'string' && /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(value)
}

export class GameAccessError extends Error {}
export class MissingGameError extends Error {}

export async function getGameSession(id?: string, signal?: AbortSignal) {
  if (id !== undefined && !isGameId(id)) throw new MissingGameError('게임 주소를 확인해 주세요.')
  const url = id === undefined ? '/api/games' : `/api/games/${id}`
  const response = await fetch(url, {
    method: id === undefined ? 'POST' : 'GET',
    headers: getAuthHeaders(),
    signal,
    cache: 'no-store',
  })
  if (!response.ok) {
    const error = await response.json().catch(() => null)
    if (response.status === 401 || response.status === 403) {
      throw new GameAccessError('이 게임을 시작한 계정으로 로그인해 주세요.')
    }
    if (response.status === 404 && error?.code === 'GAME_NOT_FOUND') {
      throw new MissingGameError('저장된 게임을 찾을 수 없습니다.')
    }
    throw new Error(id === undefined ? '게임을 생성하지 못했습니다.' : '게임을 불러오지 못했습니다.')
  }
  return readGameResponse(response, id)
}

export class GameActionError extends Error {}

export function submitTrade(gameId: string, assetId: string, side: TradeSide, quantity: number) {
  return postGameAction(gameId, 'trades', { assetId, side, quantity })
}

export function startDanta(gameId: string, assetId: string, budget: number, quantity: number) {
  return postGameAction(gameId, 'danta/start', { assetId, budget, quantity })
}

export function tradeDanta(gameId: string, side: TradeSide, price: number) {
  return postGameAction(gameId, 'danta/trades', { side, price })
}

export function finishDanta(gameId: string, price: number) {
  return postGameAction(gameId, 'danta/finish', { price })
}

export function cancelDanta(gameId: string) {
  return postGameAction(gameId, 'danta/cancel', {})
}

export function acknowledgeSettlement(gameId: string, reportId: string) {
  return postGameAction(gameId, `settlements/${encodeURIComponent(reportId)}/ack`, {})
}

export async function advanceGameMonth(gameId: string, currentMonth: number) {
  const session = await postGameAction(gameId, 'months/next', { currentMonth })
  const transition = session.game.eventChain.lastTransition
  const report = session.game.pendingSettlement
  const skipped = transition?.extraMonthsSkipped
    ?? (report?.fromMonth === currentMonth && report.toMonth === session.game.currentMonth ? report.toMonth - currentMonth - 1 : 0)
  if (skipped < 0 || skipped > 1 || session.game.currentMonth !== currentMonth + 1 + skipped
    || (session.game.eventChain.news.length > 0 && !transition)
    || (transition && (transition.fromMonth !== currentMonth || transition.toMonth !== session.game.currentMonth))) {
    throw new Error('진행된 월을 확인해 주세요.')
  }
  return session
}

export async function selectGameAugment(gameId: string, currentMonth: number, selectedAugmentId: string) {
  const session = await postGameAction(gameId, 'augments/select', { currentMonth, selectedAugmentId })
  if (session.game.currentMonth !== currentMonth || session.game.pendingAugments.length > 0) {
    throw new Error('증강 선택 결과를 확인해 주세요.')
  }
  return session
}

async function postGameAction(gameId: string, path: string, body: object) {
  if (!isGameId(gameId)) throw new MissingGameError('게임 주소를 확인해 주세요.')
  const response = await fetch(`/api/games/${gameId}/${path}`, {
    method: 'POST',
    headers: getAuthHeaders(true),
    body: JSON.stringify(body),
  })
  if (!response.ok) {
    const error = await response.json().catch(() => null)
    const engineFailed = error?.code === 'MARKET_ENGINE_UNAVAILABLE' || error?.code === 'INVALID_MARKET_RESPONSE'
    if ((response.status >= 400 && response.status < 500) || engineFailed) {
      const fallback = path.startsWith('danta/') ? '단타 요청을 처리할 수 없습니다.'
        : path === 'trades' ? '주문이 거절됐습니다.' : '다음 달로 진행할 수 없습니다.'
      throw new GameActionError(typeof error?.message === 'string' ? error.message : fallback)
    }
    throw new Error('게임 요청의 결과를 확인할 수 없습니다.')
  }
  return readGameResponse(response, gameId)
}

async function readGameResponse(response: Response, id?: string): Promise<GameSession> {
  const data: GameResponse = await response.json()
  if (
    !isGameId(data.gameId)
    || (id && data.gameId.toLowerCase() !== id.toLowerCase())
    || !Array.isArray(data.assets)
    || !Array.isArray(data.trades)
    || !Array.isArray(data.eventHistory)
    || !Array.isArray(data.portfolio?.holdings)
    || !Number.isSafeInteger(data.cash)
    || !Number.isInteger(data.currentMonth) || data.currentMonth < 1 || data.currentMonth > 12
    || data.totalMonths !== 12 || (data.status === 'FINISHED') !== (data.currentMonth === 12)
    || !data.marketEvent
    || !data.positions
    || !data.histories
    || !['PLAYING', 'FINISHED'].includes(data.status)
  ) {
    throw new Error('게임 응답을 확인해 주세요.')
  }

  const discoveredEvents: GameState['discoveredEvents'] = {}
  for (const { eventId, month } of data.eventHistory) {
    discoveredEvents[eventId] = Math.min(discoveredEvents[eventId] ?? month, month)
  }
  const game: GameState = {
    currentMonth: data.currentMonth,
    totalMonths: data.totalMonths,
    initialCash: data.initialCash,
    cash: data.cash,
    status: data.status,
    positions: data.positions,
    trades: data.trades,
    histories: data.histories,
    assets: data.assets.map((asset) => ({
      ...asset,
      trend: data.histories[asset.id].map((point) => point.price),
    })),
    portfolio: data.portfolio,
    marketEvent: { ...data.marketEvent, eventId: data.marketEvent.eventId ?? undefined },
    discoveredEvents,
    pendingEventId: null,
    quests: data.quests ?? [],
    feedback: null,
    dantaUsesMonth: Number.isInteger(data.dantaUsesMonth) ? data.dantaUsesMonth : 0,
    dantaSession: data.dantaSession ?? null,
    pendingAugments: Array.isArray(data.pendingAugments) ? data.pendingAugments : [],
    activeAugments: Array.isArray(data.activeAugments) ? data.activeAugments : [],
    eventChain: readEventChain(data.eventChain, data.currentMonth),
    canTrade: data.canTrade ?? (data.status === 'PLAYING' && !(data.pendingAugments?.length)),
    newsTriggerCount: typeof data.newsTriggerCount === 'number' ? data.newsTriggerCount : 0,
    pendingSettlement: data.pendingSettlement ?? null,
  }
  return { gameId: data.gameId, game }
}
