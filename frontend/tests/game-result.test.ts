import assert from 'node:assert/strict'
import { test } from 'node:test'
import { submitGameResult } from '../src/services/gameResult.ts'

const gameId = '12345678-1234-4321-aaaa-0123456789ab'
const nickname = '🚀'.repeat(49) + '별'
const result = { gameId, nickname, totalAssets: 10_345_000, returnRate: 3.45 }

test('유니코드 50자 닉네임의 양끝 공백만 정리해서 보내고 서버 점수를 반환한다', async context => {
  const fetch = context.mock.method(globalThis, 'fetch', async (url: string, options: RequestInit) => {
    assert.equal(url, `/api/games/${gameId}/result`)
    assert.equal(options.method, 'POST')
    assert.equal(new Headers(options.headers).get('Content-Type'), 'application/json')
    assert.deepEqual(JSON.parse(String(options.body)), { nickname })
    return Response.json(result, { status: 201 })
  })
  assert.deepEqual(await submitGameResult(gameId, '　' + nickname + '  '), result)
  assert.equal(fetch.mock.callCount(), 1)
})

test('빈 닉네임·51자·제어 문자·잘못된 UUID는 서버 요청 전에 거부한다', async context => {
  const fetch = context.mock.method(globalThis, 'fetch')
  for (const name of ['　 ', nickname + '별', '별\n달', '별\t', '\u2028', '\ud800']) {
    await assert.rejects(submitGameResult(gameId, name), /닉네임/)
  }
  await assert.rejects(submitGameResult('bad', '별'), /게임 주소/)
  assert.equal(fetch.mock.callCount(), 0)
})

test('중복 제출만 완료로 처리하고 미종료·범위 초과·손상된 응답은 오류를 표시한다', async context => {
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json({ code: 'RESULT_ALREADY_SUBMITTED' }, { status: 409 }))
  assert.equal(await submitGameResult(gameId, '다른 이름'), null)
  for (const [code, status] of [['GAME_NOT_FINISHED', 409], ['RESULT_OUT_OF_RANGE', 422]] as const) {
    fetch.mock.mockImplementation(async () => Response.json({ code, message: code }, { status }))
    await assert.rejects(submitGameResult(gameId, '별'), new RegExp(code))
  }
  fetch.mock.mockImplementation(async () => Response.json({ ...result, gameId: 'other' }, { status: 201 }))
  await assert.rejects(submitGameResult(gameId, '별'), /응답/)
  assert.equal(fetch.mock.callCount(), 4)
})
