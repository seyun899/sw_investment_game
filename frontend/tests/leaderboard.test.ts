import assert from 'node:assert/strict'
import { test } from 'node:test'
import { createElement } from 'react'
import { renderToStaticMarkup } from 'react-dom/server'
import { createServer } from 'vite'
import { getLeaderboard } from '../src/services/leaderboard.ts'

const rows = [
  { rank: 1, nickname: '별', totalAssets: 11_000_000, returnRate: 10 },
  { rank: 1, nickname: '달', totalAssets: 11_000_000, returnRate: 10 },
  { rank: 3, nickname: '별', totalAssets: 9_500_000, returnRate: -5 },
]

test('랭킹 API에서 받은 순서와 공동 순위를 유지하고 빈 배열을 허용한다', async (context) => {
  const signal = new AbortController().signal
  const request = context.mock.method(globalThis, 'fetch', async (url: string, options: RequestInit) => {
    assert.equal(url, '/api/leaderboard')
    assert.equal(options.signal, signal)
    return Response.json(rows)
  })
  assert.deepEqual(await getLeaderboard(signal), rows)
  request.mock.mockImplementation(async () => Response.json([]))
  assert.deepEqual(await getLeaderboard(signal), [])
})

test('랭킹 조회 실패와 잘못된 응답을 빈 순위표로 처리하지 않는다', async (context) => {
  const signal = new AbortController().signal
  const request = context.mock.method(globalThis, 'fetch', async () => new Response(null, { status: 503 }))
  await assert.rejects(getLeaderboard(signal), /503/)
  request.mock.mockImplementation(async () => Response.json([{ nickname: '별' }]))
  await assert.rejects(getLeaderboard(signal), /응답 형식/)
})

test('순위표는 서버의 네 필드를 표시하고 빈 목록은 별도 안내한다', async () => {
  const server = await createServer({ server: { middlewareMode: true, hmr: false }, appType: 'custom' })
  try {
    const { LeaderboardTable } = await server.ssrLoadModule('/src/components/Leaderboard.tsx')
    const markup = renderToStaticMarkup(createElement(LeaderboardTable, { rows }))
    const tableRows = markup.split('<tbody>')[1].split('</tbody>')[0].match(/<tr>.*?<\/tr>/gs)!
    assert.equal(tableRows.length, 3)
    assert.match(tableRows[0], /rank-1">1<.*별.*11,000,000.*\+10\.00%/s)
    assert.match(tableRows[1], /rank-1">1<.*달/s)
    assert.match(tableRows[2], /rank-3">3<.*별.*9,500,000.*-5\.00%/s)
    const empty = renderToStaticMarkup(createElement(LeaderboardTable, { rows: [] }))
    assert.match(empty, /아직 등록된 기록이 없습니다/)
    assert.doesNotMatch(empty, /<table/)
  } finally {
    await server.close()
  }
})
