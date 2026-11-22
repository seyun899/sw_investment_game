export interface LeaderboardEntry {
  rank: number
  nickname: string
  totalAssets: number
  returnRate: number
}

export async function getLeaderboard(signal: AbortSignal): Promise<LeaderboardEntry[]> {
  const response = await fetch('/api/leaderboard', { signal, headers: { Accept: 'application/json' } })
  if (!response.ok) throw new Error(`랭킹 조회 실패 (HTTP ${response.status})`)
  const rows: unknown = await response.json()
  if (!Array.isArray(rows) || !rows.every((row) => row && Number.isInteger(row.rank) && row.rank > 0
    && typeof row.nickname === 'string' && Number.isSafeInteger(row.totalAssets) && Number.isFinite(row.returnRate))) {
    throw new Error('랭킹 응답 형식이 올바르지 않습니다.')
  }
  return rows
}
