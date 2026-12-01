import type { GameState } from '../types/game.ts'

export function getAchievements(game: GameState) {
  const boughtCategories = new Set(game.trades.filter((trade) => trade.side === 'buy')
    .map((trade) => game.assets.find((asset) => asset.id === trade.assetId)?.category).filter(Boolean))
  const discovered = Object.keys(game.discoveredEvents).length
  return [
    { id: 'first-trade', number: '01', title: '투자의 첫걸음', description: '첫 매수 거래를 완료하세요.', progress: Math.min(1, game.trades.filter((trade) => trade.side === 'buy').length), target: 1 },
    { id: 'diversify', number: '02', title: '은하 포트폴리오', description: '서로 다른 3개 카테고리의 종목을 매수하세요.', progress: Math.min(3, boughtCategories.size), target: 3 },
    { id: 'first-news', number: '03', title: '첫 번째 선택', description: '첫 일반 이벤트를 선택하고 도감에 기록하세요.', progress: Math.min(1, discovered), target: 1 },
    { id: 'finish', number: '04', title: '12개월의 항해', description: '마지막 달까지 투자 여정을 완료하세요.', progress: game.currentMonth, target: game.totalMonths },
  ].map((achievement) => ({ ...achievement, unlocked: achievement.progress >= achievement.target }))
}
