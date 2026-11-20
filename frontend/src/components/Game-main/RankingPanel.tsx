import type { GameState } from '../../types/game'
import { getRankings } from '../../utils/gameProgress'
import { formatSignedWon, formatWon } from './formatters'

const signedRate = (rate: number) => `${rate > 0 ? '+' : rate < 0 ? '−' : ''}${Math.abs(rate).toFixed(2)}%`
const directionClass = (value: number) => value > 0 ? 'up' : value < 0 ? 'down' : 'flat'

export default function RankingPanel({ game }: { game: GameState }) {
  const rankings = getRankings(game)
  const me = rankings.find((player) => player.isMe)!
  return (
    <section className="ranking-panel game-panel" aria-labelledby="ranking-heading">
      <div className="section-heading"><div><span className="section-eyebrow">GALAXY LEADERBOARD</span><h2 id="ranking-heading">투자자 랭킹</h2>
        <p>총자산이 높은 투자자부터 순위를 확인하세요.</p></div><span className="section-month">{game.currentMonth}개월 기준 · 참가자 4명</span></div>
      <div className="my-ranking"><div className="my-rank-number"><span>나의 현재 순위</span><strong>{me.rank}<span>위 / 4</span></strong></div>
        <dl><div><dt>총자산</dt><dd>{formatWon(me.totalAssets)}</dd></div><div><dt>CASH · 보유 현금</dt><dd>{formatWon(me.cash)}</dd></div><div><dt>수익률</dt><dd className={directionClass(me.returnRate)}>{signedRate(me.returnRate)}</dd></div></dl>
      </div>
      <div className="ranking-table-scroll" tabIndex={0} role="region" aria-label="투자자 랭킹 표, 좁은 화면에서는 좌우로 스크롤하세요">
        <table className="ranking-table"><caption className="sr-only">총자산 내림차순 투자자 4명의 현금, 평가 금액, 손익 및 수익률</caption>
          <thead><tr><th scope="col">순위</th><th scope="col">투자자</th><th scope="col">CASH · 보유 현금</th><th scope="col">보유 주식 평가액</th><th scope="col">총자산</th><th scope="col">총손익</th><th scope="col">수익률</th></tr></thead>
          <tbody>{rankings.map((player) => <tr className={player.isMe ? 'is-me' : ''} key={player.id}>
            <td><span className={`rank-medal rank-${player.rank}`}>{String(player.rank).padStart(2, '0')}</span></td>
            <th scope="row"><span className="rank-nickname">{player.nickname}{player.isMe && <span className="me-badge">ME</span>}</span><span className="rank-tag">{player.tag}</span></th>
            <td>{formatWon(player.cash)}</td><td>{formatWon(player.holdingsValue)}</td><td className="ranking-total">{formatWon(player.totalAssets)}</td>
            <td className={directionClass(player.profit)}>{formatSignedWon(player.profit)}</td><td className={directionClass(player.returnRate)}>{signedRate(player.returnRate)}</td>
          </tr>)}</tbody>
        </table>
      </div>
      <p className="section-footnote">샘플 참가자 3명과 내 현재 기록입니다. 월 진행 시 현재 주가로 다시 평가하며, 내 거래 결과도 즉시 반영됩니다. 동률은 공동 순위로 표시합니다.</p>
    </section>
  )
}
