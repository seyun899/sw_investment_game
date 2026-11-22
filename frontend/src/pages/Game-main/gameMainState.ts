import type { GameState, MarketUpdate, NewsEventId, TradeFeedback } from '../../types/game.ts'
import { createInitialGameState, gameReducer } from '../../utils/gameState.ts'
import { gameUiReducer, initialGameUiState } from './gameUi.ts'
import type { GameUiAction } from './gameUi.ts'

export function createGameMainState(game: GameState = createInitialGameState()) {
  return { game, ui: { ...initialGameUiState, selectedAssetId: game.assets.at(0)?.id ?? null } }
}

export type GameMainState = ReturnType<typeof createGameMainState>
export type GameMainAction = GameUiAction
  | { type: 'serverResult'; game?: GameState; feedback: TradeFeedback | null }
  | { type: 'executeTrade' }
  | { type: 'advanceMonth'; update: MarketUpdate }
  | { type: 'selectEvent'; eventId: NewsEventId }

export function gameMainReducer(state: GameMainState, action: GameMainAction): GameMainState {
  if (action.type === 'serverResult') {
    const game = action.game ?? state.game
    const pendingEventId = game.currentMonth === state.game.currentMonth ? state.game.pendingEventId : null
    return { ...state, game: { ...game, pendingEventId, feedback: action.feedback } }
  }
  if (action.type === 'executeTrade') {
    if (state.ui.quantityError) {
      return { ...state, game: { ...state.game, feedback: { kind: 'error', message: state.ui.quantityError } } }
    }
    return {
      ...state,
      game: gameReducer(state.game, {
        type: 'executeTrade',
        assetId: state.ui.selectedAssetId,
        side: state.ui.tradeSide,
        quantityInput: state.ui.quantityInput,
      }),
    }
  }
  if (action.type === 'advanceMonth' || action.type === 'selectEvent') {
    const game = gameReducer(state.game, action)
    return game === state.game ? state : { ...state, game }
  }

  const ui = gameUiReducer(state.ui, action, state.game.assets)
  const clearsFeedback = action.type === 'selectAsset' || action.type === 'selectCategory'
    || action.type === 'selectTradeSide' || action.type === 'setQuantity'
  return { game: clearsFeedback ? { ...state.game, feedback: null } : state.game, ui }
}
