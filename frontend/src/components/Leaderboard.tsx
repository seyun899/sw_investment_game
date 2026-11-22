import { useEffect, useState } from 'react'
import { getLeaderboard, type LeaderboardEntry } from '../services/leaderboard'
import { formatPercent, formatWon } from './Game-main/formatters'
import './Leaderboard.css'

type Result = { status: 'loading' } | { status: 'error' } | { status: 'ready'; rows: LeaderboardEntry[] }

export default function Leaderboard() {
  const [result, setResult] = useState<Result>({ status: 'loading' })
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    getLeaderboard(controller.signal).then((rows) => {
      if (!controller.signal.aborted) setResult({ status: 'ready', rows })
    }).catch(() => {
      if (!controller.signal.aborted) setResult({ status: 'error' })
    })
    return () => controller.abort()
  }, [attempt])

  if (result.status === 'loading') return <p className="leaderboard-status" role="status">랭킹을 불러오는 중입니다.</p>
  if (result.status === 'error') return <div className="leaderboard-status">
    <p role="alert">랭킹을 불러오지 못했습니다.</p>
    <button type="button" onClick={() => { setResult({ status: 'loading' }); setAttempt(attempt + 1) }}>다시 시도</button>
  </div>
  return <LeaderboardTable rows={result.rows} />
}

export function LeaderboardTable({ rows }: { rows: LeaderboardEntry[] }) {
  if (rows.length === 0) return <p className="leaderboard-status" role="status">아직 등록된 기록이 없습니다.</p>
  return (
    <div className="ranking-table-scroll" tabIndex={0} role="region" aria-label="투자자 순위표">
      <table className="ranking-table">
        <caption className="sr-only">제출된 게임의 최종 투자 성적</caption>
        <thead><tr><th scope="col">순위</th><th scope="col">닉네임</th><th scope="col">최종 자산</th><th scope="col">수익률</th></tr></thead>
        <tbody>{rows.map((entry, index) => <tr key={index}>
          <td><span className={`rank-medal rank-${entry.rank}`}>{entry.rank}</span></td>
          <th scope="row">{entry.nickname}</th>
          <td className="ranking-total">{formatWon(entry.totalAssets)}</td>
          <td>{entry.returnRate > 0 ? '+' : ''}{formatPercent(entry.returnRate)}</td>
        </tr>)}</tbody>
      </table>
    </div>
  )
}
