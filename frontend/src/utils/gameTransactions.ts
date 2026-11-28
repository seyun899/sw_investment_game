import type { GameAsset, GameState, TradeSide } from '../types/game.ts'
import { getAvailableQuantity } from './gameCalculations.ts'

export const QUANTITY_ERROR = '거래 수량은 양의 정수로 입력해 주세요.'

export type TradeValidation =
  | { ok: true; asset: GameAsset; quantity: number; totalAmount: number }
  | { ok: false; message: string }

export function validateTrade(game: GameState, assetId: string | null, side: TradeSide, quantityInput: string): TradeValidation {
  if (game.status === 'FINISHED') return { ok: false, message: '종료된 게임에서는 거래할 수 없습니다.' }
  if (game.pendingAugments.length > 0) return { ok: false, message: '이번 달 증강을 먼저 선택해 주세요.' }
  if (game.canTrade === false) return { ok: false, message: '현재는 거래할 수 없습니다.' }
  const asset = game.assets.find((item) => item.id === assetId)
  if (!asset) return { ok: false, message: '거래할 종목을 먼저 선택해 주세요.' }
  if (!Number.isSafeInteger(asset.price) || asset.price <= 0) {
    return { ok: false, message: '유효한 종목 가격이 없어 거래할 수 없습니다.' }
  }

  const quantity = Number(quantityInput)
  if (!/^\d+$/.test(quantityInput) || !Number.isSafeInteger(quantity) || quantity <= 0) {
    return { ok: false, message: QUANTITY_ERROR }
  }
  if (quantity > 2_147_483_647) return { ok: false, message: '거래 수량은 2,147,483,647주까지 입력할 수 있습니다.' }
  const totalAmount = asset.price * quantity
  if (!Number.isSafeInteger(totalAmount)) return { ok: false, message: '거래 금액이 너무 큽니다. 수량을 줄여 주세요.' }
  if (side === 'buy' && totalAmount > game.cash) return { ok: false, message: '잔액이 부족합니다. 매수 수량을 줄여 주세요.' }
  if (side === 'sell' && quantity > (game.positions[asset.id]?.quantity ?? 0)) {
    return { ok: false, message: '보유 수량이 부족합니다. 매도 수량을 확인해 주세요.' }
  }
  if (side === 'sell' && !Number.isSafeInteger(game.cash + totalAmount)) {
    return { ok: false, message: '거래 금액을 계산할 수 없습니다.' }
  }
  return { ok: true, asset, quantity, totalAmount }
}

export function getTradeEstimate(game: GameState, assetId: string | null, side: TradeSide, quantityInput: string) {
  const asset = game.assets.find((item) => item.id === assetId)
  const rawQuantity = Number(quantityInput || 0)
  const quantity = /^\d*$/.test(quantityInput) && Number.isSafeInteger(rawQuantity) && rawQuantity >= 0 ? rawQuantity : 0
  const amount = (asset?.price ?? 0) * quantity
  const estimatedAmount = Number.isSafeInteger(amount) ? amount : null
  const validation = validateTrade(game, assetId, side, quantityInput)

  return {
    quantity,
    availableQuantity: getAvailableQuantity(game, assetId, side),
    estimatedAmount,
    cashAfterTrade: validation.ok ? game.cash + (side === 'buy' ? -validation.totalAmount : validation.totalAmount) : null,
    error: validation.ok ? null : validation.message,
  }
}

export type TradeEstimate = ReturnType<typeof getTradeEstimate>
