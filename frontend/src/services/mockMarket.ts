import { newsEvents } from '../data/newsEvents.ts'
import type { GameState, MarketUpdate } from '../types/game.ts'

// 프론트엔드 시연용 변동률입니다. 서버의 랜덤 시드·이벤트 효과 정책과 독립적입니다.
// API 연결 시 이 함수 대신 서버 응답을 MarketUpdate로 변환해 전달합니다.
export function createMockMarketUpdate(game: GameState): MarketUpdate | null {
  if (game.currentMonth >= game.totalMonths) return null
  const month = game.currentMonth + 1
  const event = newsEvents.find((item) => item.id === game.pendingEventId)
    ?? newsEvents[(month - 2) % newsEvents.length]
  const direction = month % 2 === 0 ? 1 : -1
  const prices = Object.fromEntries(game.assets.map((asset, index) => {
    const demoRate = direction * 0.012 + (((index + month) % 7) - 3) * 0.009
    const eventRate = event.effects.find((effect) => effect.category === asset.category)?.rate ?? 0
    return [asset.id, Math.max(1, Math.round(asset.price * (1 + demoRate + eventRate)))]
  }))
  return { month, prices, event: { eventId: event.id, title: event.title, description: event.description, countdown: `${month}개월` } }
}
