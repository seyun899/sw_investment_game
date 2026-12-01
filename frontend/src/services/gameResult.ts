import { getAccessToken, getAuthHeaders } from './auth.ts'
import { GameActionError, isGameId, MissingGameError } from './games.ts'

export interface GameResult {
  gameId: string
  nickname: string
  totalAssets: number
  returnRate: number
}

export async function submitGameResult(gameId: string, input: string): Promise<GameResult | null> {
  if (!isGameId(gameId)) throw new MissingGameError('게임 주소를 확인해 주세요.')
  const nickname = input.replace(/^\p{Zs}+|\p{Zs}+$/gu, '')
  const member = Boolean(getAccessToken())
  if (!member && (!nickname || Array.from(nickname).length > 50 || /[\p{Cc}\p{Cs}\p{Zl}\p{Zp}]/u.test(nickname))) {
    throw new GameActionError('닉네임은 줄바꿈과 제어 문자 없이 1~50자로 입력해 주세요.')
  }

  const response = await fetch(`/api/games/${gameId}/result`, {
    method: 'POST',
    headers: getAuthHeaders(true),
    body: JSON.stringify(member ? {} : { nickname }),
  })
  const data = await response.json().catch(() => null)
  if (response.status === 409 && data?.code === 'RESULT_ALREADY_SUBMITTED') return null
  if (!response.ok && typeof data?.message === 'string') throw new GameActionError(data.message)
  if (response.status !== 201 || data?.gameId !== gameId || typeof data.nickname !== 'string'
    || !Number.isSafeInteger(data.totalAssets) || !Number.isFinite(data.returnRate)) {
    throw new Error('결과 제출 응답을 확인할 수 없습니다.')
  }
  return data
}
