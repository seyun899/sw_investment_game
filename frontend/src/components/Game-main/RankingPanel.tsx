import Leaderboard from '../Leaderboard'

export default function RankingPanel() {
  return (
    <section className="ranking-panel game-panel" aria-labelledby="ranking-heading">
      <div className="section-heading"><h2 id="ranking-heading">투자자 랭킹</h2></div>
      <Leaderboard />
    </section>
  )
}
