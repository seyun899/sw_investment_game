import { rankingPlayers } from '../data/rankingPlayers.ts'
import type { GameState } from '../types/game.ts'
import { getGameSummary } from './gameCalculations.ts'

export function getRankings(game: GameState) {
  const summary = getGameSummary(game)
  const players = rankingPlayers.map((player) => {
    const holdingsValue = game.assets.reduce((sum, asset) => sum + (player.quantities[asset.id] ?? 0) * asset.price, 0)
    const totalAssets = player.cash + holdingsValue
    return { ...player, isMe: false, holdingsValue, totalAssets,
      profit: totalAssets - game.initialCash, returnRate: (totalAssets - game.initialCash) / game.initialCash * 100 }
  })
  return [...players, { id: 'me', nickname: '나의 투자', tag: '지금 플레이 중', isMe: true,
    cash: summary.cash, holdingsValue: summary.holdingsValue, totalAssets: summary.totalAssets,
    profit: summary.totalAssets - game.initialCash, returnRate: summary.returnRate }]
    .sort((a, b) => b.totalAssets - a.totalAssets || a.id.localeCompare(b.id))
    .map((player, _index, sorted) => ({ ...player, rank: sorted.findIndex((entry) => entry.totalAssets === player.totalAssets) + 1 }))
}

export function getAchievements(game: GameState) {
  const boughtCategories = new Set(game.trades.filter((trade) => trade.side === 'buy')
    .map((trade) => game.assets.find((asset) => asset.id === trade.assetId)?.category).filter(Boolean))
  const discovered = Object.keys(game.discoveredEvents).length
  return [
    { id: 'first-trade', number: '01', title: '투자의 첫걸음', description: '첫 매수 거래를 완료하세요.', progress: Math.min(1, game.trades.filter((trade) => trade.side === 'buy').length), target: 1 },
    { id: 'diversify', number: '02', title: '은하 포트폴리오', description: '서로 다른 3개 카테고리의 종목을 매수하세요.', progress: Math.min(3, boughtCategories.size), target: 3 },
    { id: 'first-news', number: '03', title: '미지의 소식', description: '첫 이벤트를 발견하고 뉴스 카드를 공개하세요.', progress: Math.min(1, discovered), target: 1 },
    { id: 'finish', number: '04', title: '12개월의 항해', description: '마지막 달까지 투자 여정을 완료하세요.', progress: game.currentMonth, target: game.totalMonths },
  ].map((achievement) => ({ ...achievement, unlocked: achievement.progress >= achievement.target }))
}
