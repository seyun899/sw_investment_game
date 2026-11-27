// 기존 import 경로와 호환되도록 분리된 데이터 파일을 다시 내보냅니다.
export { gameConfig } from './basicData.ts'
export { assetCategories, assetDetails, assets } from './stocks.ts'
export { initialMarketEvent, mockMarketEvents } from './events.ts'

export type {
  AssetCategory,
  AssetDetailData,
  AssetFilter,
  GameAsset,
  GameTrade,
  PortfolioHolding,
  PricePoint,
  TradeSide,
} from '../types/game'
