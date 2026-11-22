import { useRef, useState, type FormEvent } from 'react'
import { GameActionError } from '../../services/games'
import { submitGameResult, type GameResult } from '../../services/gameResult'
import { formatPercent, formatWon } from './formatters'

interface Props {
  gameId: string
  totalAssets: number
  returnRate: number
  onShowRanking: () => void
}

export default function GameResultPanel({ gameId, totalAssets, returnRate, onShowRanking }: Props) {
  const storageKey = `galaxy-exchange.result.${gameId}`
  const [submitted, setSubmitted] = useState(() => {
    try { return localStorage.getItem(storageKey) === 'submitted' } catch { return false }
  })
  const [nickname, setNickname] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const [receipt, setReceipt] = useState<GameResult | null>(null)
  const sending = useRef(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (sending.current || submitted) return
    sending.current = true
    setPending(true)
    setError('')
    try {
      const result = await submitGameResult(gameId, nickname)
      setReceipt(result)
      setSubmitted(true)
      try { localStorage.setItem(storageKey, 'submitted') } catch {
        // The server still enforces one submission per game if storage is unavailable.
      }
      onShowRanking()
    } catch (cause) {
      setError(cause instanceof GameActionError ? cause.message : '제출 여부를 확인하지 못했습니다. 같은 닉네임으로 다시 시도해 주세요.')
    } finally {
      sending.current = false
      setPending(false)
    }
  }

  const rate = receipt?.returnRate ?? returnRate
  return (
    <section className="game-result game-panel" aria-labelledby="game-result-heading">
      <div>
        <h2 id="game-result-heading">최종 투자 성적</h2>
        <p>최종 자산 <strong>{formatWon(receipt?.totalAssets ?? totalAssets)}</strong> · 수익률 <strong>{rate > 0 ? '+' : ''}{formatPercent(rate)}</strong></p>
      </div>
      {submitted ? <div>
        <p role="status">{receipt ? `${receipt.nickname}님의 결과를 랭킹에 등록했습니다.` : '이미 랭킹에 등록된 게임입니다.'}</p>
        <button type="button" className="filter-button" onClick={onShowRanking}>랭킹 보기</button>
      </div> : <form onSubmit={submit}>
        <label htmlFor="result-nickname">랭킹에 표시할 닉네임 (1~50자)</label>
        <div className="result-input-row">
          <input id="result-nickname" value={nickname} autoComplete="nickname" disabled={pending}
            aria-describedby={error ? 'result-error' : undefined}
            onChange={event => { setNickname(event.target.value); setError('') }} />
          <button className="filter-button" type="submit" disabled={pending}>{pending ? '제출 중…' : '랭킹에 등록'}</button>
        </div>
        {error && <p id="result-error" role="alert">{error}</p>}
      </form>}
    </section>
  )
}
