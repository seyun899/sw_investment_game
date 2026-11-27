import type { GameState, GameSummary, MarketOverviewData, PortfolioHolding, TradeSide } from '../types/game.ts'

export function getPortfolioHoldings(game: GameState): PortfolioHolding[] {
  if (game.portfolio) return game.portfolio.holdings
  const values = game.assets.flatMap((asset) => {
    const position = game.positions[asset.id]
    if (!position || !Number.isSafeInteger(position.quantity) || position.quantity <= 0) return []

    const averagePrice = Number.isFinite(position.averagePrice) && position.averagePrice > 0 ? position.averagePrice : 0
    const valuation = position.quantity * asset.price
    const profit = averagePrice > 0 ? (asset.price - averagePrice) * position.quantity : 0
    return [{
      assetId: asset.id,
      ...position,
      averagePrice,
      valuation,
      profit,
      returnRate: averagePrice > 0 ? (asset.price - averagePrice) / averagePrice * 100 : 0,
      allocation: 0,
    }]
  })
  const totalAssets = game.cash + values.reduce((sum, holding) => sum + holding.valuation, 0)
  return values.map((holding) => ({
    ...holding,
    allocation: totalAssets > 0 ? holding.valuation / totalAssets * 100 : 0,
  }))
}

export function getGameSummary(game: GameState, holdings = getPortfolioHoldings(game)): GameSummary {
  if (game.portfolio) {
    return { ...game.portfolio, currentMonth: game.currentMonth, totalMonths: game.totalMonths, initialCash: game.initialCash }
  }
  const holdingsValue = holdings.reduce((sum, holding) => sum + holding.valuation, 0)
  const totalAssets = game.cash + holdingsValue

  return {
    currentMonth: game.currentMonth,
    totalMonths: game.totalMonths,
    initialCash: game.initialCash,
    cash: game.cash,
    holdingsValue,
    totalAssets,
    returnRate: game.initialCash > 0 ? (totalAssets - game.initialCash) / game.initialCash * 100 : 0,
    holdingsProfit: holdings.reduce((sum, holding) => sum + holding.profit, 0),
    cashAllocation: totalAssets > 0 ? game.cash / totalAssets * 100 : 0,
  }
}

export function getAvailableQuantity(game: GameState, assetId: string | null, side: TradeSide): number {
  const asset = game.assets.find((item) => item.id === assetId)
  if (!asset || !Number.isSafeInteger(asset.price) || asset.price <= 0) return 0
  return side === 'buy'
    ? Math.max(0, Math.floor(game.cash / asset.price))
    : game.positions[asset.id]?.quantity ?? 0
}

export function getMarketOverview(game: GameState): MarketOverviewData {
  const count = game.assets.length
  let index = 0
  let previousIndex = 0
  for (const asset of game.assets) {
    const history = game.histories[asset.id] ?? []
    const initialPrice = history[0]?.price ?? asset.price
    const previousPrice = history.at(-2)?.price ?? initialPrice
    index += asset.price / initialPrice
    previousIndex += previousPrice / initialPrice
  }
  index = count > 0 ? index / count * 1_000 : 1_000
  previousIndex = count > 0 ? previousIndex / count * 1_000 : 1_000
  const changeRate = previousIndex > 0 ? (index - previousIndex) / previousIndex * 100 : 0

  return {
    index,
    changeRate,
    sentiment: game.currentMonth === 1 ? '시장 개장' : changeRate > 0.1 ? '상승세' : changeRate < -0.1 ? '하락세' : '혼조세',
    gainers: game.assets.filter((asset) => asset.changeRate > 0).sort((a, b) => b.changeRate - a.changeRate).slice(0, 3).map((asset) => asset.id),
    losers: game.assets.filter((asset) => asset.changeRate < 0).sort((a, b) => a.changeRate - b.changeRate).slice(0, 3).map((asset) => asset.id),
  }
}
