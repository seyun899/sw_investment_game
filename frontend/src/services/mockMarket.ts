import { mockMarketEvents } from '../data/mockGameData.ts'
import type { GameState, MarketUpdate } from '../types/game.ts'

// 프론트엔드 시연 전용 규칙입니다. 실제 랜덤 시드·이벤트 효과 정책을 정의하지 않습니다.
// API 연결 시 이 함수 대신 서버 응답을 MarketUpdate로 변환해 전달합니다.
export function createMockMarketUpdate(game: GameState): MarketUpdate | null {
  if (game.currentMonth >= game.totalMonths) return null
  const month = game.currentMonth + 1
  const direction = month % 2 === 0 ? 1 : -1
  const prices = Object.fromEntries(game.assets.map((asset, index) => {
    const demoRate = direction * 0.012 + (((index + month) % 7) - 3) * 0.009
    return [asset.id, Math.max(1, Math.round(asset.price * (1 + demoRate)))]
  }))
  const event = mockMarketEvents[(month - 2) % mockMarketEvents.length]
  return { month, prices, event: { ...event, countdown: `${month}개월` } }
}
