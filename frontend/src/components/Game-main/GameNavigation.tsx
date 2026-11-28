import type { GameSection } from '../../pages/Game-main/gameUi'
import PixelIcon from './PixelIcon'

const sections: GameSection[] = ['주식', '뉴스', '이벤트', '특수 이벤트', '랭킹', '업적']

export default function GameNavigation({ section, onSelect }: { section: GameSection; onSelect: (section: GameSection) => void }) {
  return (
    <div className="game-navigation">
      <nav className="game-menu" aria-label="게임 메뉴">
        {sections.map((item) => (
          <button className={`menu-button ${item === section ? 'is-active' : ''}`} type="button"
            aria-current={item === section ? 'page' : undefined} onClick={() => onSelect(item)} key={item}>{item}</button>
        ))}
      </nav>
      <span className="simulation-label"><PixelIcon name="sparkle" />VIRTUAL INVESTMENT SIMULATOR</span>
    </div>
  )
}
