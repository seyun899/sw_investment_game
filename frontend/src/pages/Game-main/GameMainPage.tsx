import AssetDetail from '../../components/Game-main/AssetDetail'
import AssetList from '../../components/Game-main/AssetList'
import GameHeader from '../../components/Game-main/GameHeader'
import MarketOverview from '../../components/Game-main/MarketOverview'
import NewsBanner from '../../components/Game-main/NewsBanner'
import PixelIcon from '../../components/Game-main/PixelIcon'
import PortfolioPanel from '../../components/Game-main/PortfolioPanel'
import TradePanel from '../../components/Game-main/TradePanel'
import {
  assetCategories, assets, gameSummary, marketEvent, marketOverview,
  portfolioHoldings, selectedAsset, selectedAssetDetail, tradePreview,
} from '../../data/mockGameData'
import './GameMainPage.css'

export default function GameMainPage() {
  return (
    <div className="game-main-page">
      <a className="skip-link" href="#game-content">게임 화면 바로가기</a>
      <div className="game-shell">
        <GameHeader summary={gameSummary} />
        <div className="game-navigation"><nav className="game-menu" aria-label="게임 메뉴">{['주식', '뉴스', '랭킹', '유저'].map((item) => <button className={`menu-button ${item === '주식' ? 'is-active' : ''}`} type="button" aria-current={item === '주식' ? 'page' : undefined} aria-disabled="true" key={item}>{item}</button>)}</nav><span className="simulation-label"><PixelIcon name="sparkle" />VIRTUAL INVESTMENT SIMULATOR</span></div>
        <NewsBanner event={marketEvent} />
        <main id="game-content" className="game-content">
          <div className="trading-layout">
            <section className="market-panel game-panel" aria-labelledby="market-heading"><div className="panel-heading"><h2 id="market-heading">MARKET</h2><span><span className="market-sentiment">{marketOverview.sentiment}</span> 가상 기업·ETF {assets.length}개</span></div><MarketOverview overview={marketOverview} assets={assets} /><AssetList assets={assets} categories={assetCategories} selectedAssetId={selectedAsset.id} /></section>
            <div className="detail-and-trade"><AssetDetail asset={selectedAsset} detail={selectedAssetDetail} /><TradePanel asset={selectedAsset} preview={tradePreview} /></div>
          </div>
          <PortfolioPanel holdings={portfolioHoldings} assets={assets} summary={gameSummary} />
        </main>
        <footer className="game-footer"><span>GALAXY EXCHANGE <span className="footer-divider">/</span> 나만의 투자, 나만의 우주.</span><span>시작 자금 1,000만 원 <span className="footer-divider">·</span> 12개월 투자 시뮬레이션</span></footer>
      </div>
    </div>
  )
}
