import type { GameState } from '../../types/game'
import { getAchievements } from '../../utils/gameProgress'
import PixelIcon from './PixelIcon'

export default function AchievementsPanel({ game }: { game: GameState }) {
  const achievements = getAchievements(game)
  const completed = achievements.filter((achievement) => achievement.unlocked).length
  return (
    <section className="achievements-panel game-panel" aria-labelledby="achievements-heading">
      <div className="section-heading"><div><span className="section-eyebrow">YOUR INVESTMENT JOURNEY</span><h2 id="achievements-heading">나의 업적</h2><p>작은 도전부터 시작해 나만의 투자 기록을 완성하세요.</p></div>
        <div className="collection-count"><strong>{completed}<span> / {achievements.length}</span></strong><span>달성한 업적</span></div></div>
      <div className="achievements-grid">{achievements.map((achievement) => <article key={achievement.id} className={`achievement-card ${achievement.unlocked ? 'is-complete' : ''}`}>
        <div className="achievement-icon"><PixelIcon name="sparkle" /><span>{achievement.number}</span></div><span className="achievement-state">{achievement.unlocked ? '달성 완료' : '도전 중'}</span>
        <h3>{achievement.title}</h3><p>{achievement.description}</p>
        <div className="achievement-progress"><progress value={achievement.progress} max={achievement.target} aria-label={achievement.title} /><span>{achievement.progress} / {achievement.target}</span></div>
      </article>)}</div>
    </section>
  )
}
