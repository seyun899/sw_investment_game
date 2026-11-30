import { useEffect, useRef, useState } from 'react'
import StartPage from './pages/StartPage/StartPage'
import GameMainPage from './pages/Game-main/GameMainPage'
import { getGameSession, isGameId, GameAccessError, MissingGameError, type GameSession } from './services/games'

const storageKey = 'galaxy-exchange.last-game'

function readSavedId() {
  try {
    const id = localStorage.getItem(storageKey)
    return isGameId(id) ? id : null
  } catch {
    return null
  }
}

function rememberGame(id: string | null) {
  try {
    if (id) localStorage.setItem(storageKey, id)
    else localStorage.removeItem(storageKey)
  } catch {
    // The game URL also supports reloading when browser storage is unavailable.
  }
}

function gameUrl(id: string | null) {
  const url = new URL(window.location.href)
  if (id === null) url.searchParams.delete('game')
  else url.searchParams.set('game', id)
  return url
}

function App() {
  const creating = useRef(false)
  const [requestedId] = useState(() => new URLSearchParams(window.location.search).get('game'))
  const [resumeId, setResumeId] = useState(() => requestedId ?? readSavedId())
  const [session, setSession] = useState<GameSession | null>(null)
  const [busy, setBusy] = useState<'create' | 'load' | null>(requestedId === null ? null : 'load')
  const [error, setError] = useState('')

  useEffect(() => {
    if (requestedId === null) return
    const controller = new AbortController()
    getGameSession(requestedId, controller.signal).then(session => {
      if (controller.signal.aborted) return
      rememberGame(session.gameId)
      setSession(session)
    }).catch(cause => {
      if (controller.signal.aborted) return
      if (cause instanceof MissingGameError) {
        if (readSavedId() === requestedId) rememberGame(null)
        setResumeId(readSavedId())
        window.history.replaceState(null, '', gameUrl(null))
        setError(cause.message)
      } else {
        setError(cause instanceof GameAccessError ? cause.message : '게임을 불러오지 못했습니다. 이어하기로 다시 시도해 주세요.')
      }
      setBusy(null)
    })
    return () => controller.abort()
  }, [requestedId])

  async function createGame() {
    const next = await getGameSession()
    window.history.replaceState(null, '', gameUrl(next.gameId))
    rememberGame(next.gameId)
    setResumeId(next.gameId)
    setSession(next)
  }

  async function startGame(restoreRequested = false) {
    if (busy || creating.current) return
    creating.current = true
    setBusy('create')
    setError('')
    try {
      if (restoreRequested && requestedId && requestedId === resumeId) {
        const restored = await getGameSession(requestedId)
        rememberGame(restored.gameId)
        setSession(restored)
      } else {
        await createGame()
      }
    } catch (cause) {
      creating.current = false
      setBusy(null)
      setError(cause instanceof GameAccessError ? cause.message : '게임을 시작하지 못했습니다. 다시 시도해 주세요.')
    }
  }

  return session ? <GameMainPage key={session.gameId} gameId={session.gameId} initialGame={session.game} onNewGame={createGame} /> : <StartPage onStart={startGame} busy={busy} error={error}
    onResume={resumeId === null ? undefined : () => window.location.assign(gameUrl(resumeId))} />
}

export default App
