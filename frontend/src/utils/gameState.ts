import { assets, gameConfig, initialMarketEvent } from '../data/mockGameData.ts'
import { newsEvents } from '../data/newsEvents.ts'
import type { GameAction, GameState } from '../types/game.ts'
import { validateTrade } from './gameTransactions.ts'
import { emptyEventChain } from './eventChain.ts'

export function createInitialGameState(): GameState {
  return {
    ...gameConfig,
    currentMonth: 1,
    cash: gameConfig.initialCash,
    assets: assets.map((asset) => ({ ...asset, changeRate: 0, trend: [asset.price] })),
    positions: {},
    histories: Object.fromEntries(assets.map((asset) => [asset.id, [{ month: 1, price: asset.price }]])),
    trades: [],
    marketEvent: { ...initialMarketEvent },
    pendingEventId: null,
    discoveredEvents: {},
    feedback: null,
    pendingAugments: [],
    activeAugments: [],
    newsTriggerCount: 0,
    eventChain: emptyEventChain(),
  }
}

export function gameReducer(state: GameState, action: GameAction): GameState {
  if (action.type === 'selectEvent') {
    if (state.currentMonth >= state.totalMonths || !newsEvents.some((event) => event.id === action.eventId)) return state
    return { ...state, pendingEventId: state.pendingEventId === action.eventId ? null : action.eventId }
  }
  if (action.type === 'executeTrade') {
    const result = validateTrade(state, action.assetId, action.side, action.quantityInput)
    if (!result.ok) return { ...state, feedback: { kind: 'error', message: result.message } }

    const { asset, quantity, totalAmount } = result
    const position = state.positions[asset.id]
    const positions = { ...state.positions }
    if (action.side === 'buy') {
      const oldQuantity = position?.quantity ?? 0
      const nextQuantity = oldQuantity + quantity
      positions[asset.id] = {
        quantity: nextQuantity,
        averagePrice: ((position?.averagePrice ?? 0) * oldQuantity + totalAmount) / nextQuantity,
      }
    } else if (position.quantity === quantity) {
      delete positions[asset.id]
    } else {
      positions[asset.id] = { ...position, quantity: position.quantity - quantity }
    }

    const label = action.side === 'buy' ? '매수' : '매도'
    return {
      ...state,
      portfolio: undefined,
      cash: state.cash + (action.side === 'buy' ? -totalAmount : totalAmount),
      positions,
      trades: [{
        id: `trade-${state.trades.length + 1}`,
        month: state.currentMonth,
        assetId: asset.id,
        side: action.side,
        quantity,
        price: asset.price,
        totalAmount,
      }, ...state.trades],
      feedback: { kind: 'success', message: `${asset.name} ${quantity.toLocaleString('ko-KR')}주 ${label} 완료 · ${totalAmount.toLocaleString('ko-KR')}원` },
    }
  }

  const { update } = action
  // 오래된 응답·중복 진행과 부분 가격 갱신을 차단합니다.
  if (state.currentMonth >= state.totalMonths || update.month !== state.currentMonth + 1) return state
  if (state.assets.some((asset) => !Number.isSafeInteger(update.prices[asset.id]) || update.prices[asset.id] <= 0)) return state

  return {
    ...state,
    portfolio: undefined,
    currentMonth: update.month,
    assets: state.assets.map((asset) => {
      const price = update.prices[asset.id]
      return { ...asset, price, changeRate: (price - asset.price) / asset.price * 100, trend: [...asset.trend, price] }
    }),
    histories: Object.fromEntries(state.assets.map((asset) => [
      asset.id,
      [...state.histories[asset.id], { month: update.month, price: update.prices[asset.id] }],
    ])),
    marketEvent: { ...update.event },
    pendingEventId: null,
    discoveredEvents: update.event.eventId && newsEvents.some((event) => event.id === update.event.eventId)
      ? { ...state.discoveredEvents, [update.event.eventId]: state.discoveredEvents[update.event.eventId] ?? update.month }
      : state.discoveredEvents,
    feedback: null,
  }
}
