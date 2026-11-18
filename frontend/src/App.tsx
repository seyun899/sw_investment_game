import { useState } from 'react'
import StartPage from './pages/StartPage/StartPage'
import GameMainPage from './pages/Game-main/GameMainPage'

function App() {
  const [screen, setScreen] = useState<'start' | 'game'>('start')

  return screen === 'start'
    ? <StartPage onStart={() => setScreen('game')} />
    : <GameMainPage />
}

export default App
