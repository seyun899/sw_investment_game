type PixelIconName = 'planet' | 'meteor' | 'arrow' | 'sparkle' | 'news'

const paths: Record<Exclude<PixelIconName, 'planet'>, string> = {
  meteor: 'M1 1h2v2H1zM4 4h2v2H4zM7 7h2v2H7zM7 2h2v2H7zM10 5h2v2h-2zM9 9h7v7H9zM11 11v3h3v-3z',
  arrow: 'M5 3h3v2h3v2h3v2h-3v2H8v2H5z',
  sparkle: 'M7 0h2v5h2v2h5v2h-5v2H9v5H7v-5H5V9H0V7h5V5h2z',
  news: 'M1 2h14v12H1zm2 2v8h10V4zm1 1h3v3H4zm4 0h4v1H8zm0 2h4v1H8zm-4 2h8v1H4z',
}

export default function PixelIcon({ name, className = '' }: { name: PixelIconName; className?: string }) {
  if (name === 'planet') {
    return (
      <svg className={`pixel-icon ${className}`} viewBox="0 0 32 28" fill="none" aria-hidden="true" shapeRendering="crispEdges">
        <path fill="#7651b7" d="M10 3h12v3h5v4h3v10h-5v4H9v-3H5V10h3V6h2z" />
        <path fill="#a27ad9" d="M10 6h7v3h-7zM7 10h6v3H7z" />
        <path fill="#49316c" d="M9 20h17v4H9zM13 24h9v2h-9z" />
        <path fill="#ed80d2" d="M1 15h31v3H1z" />
        <path fill="#e1a6f2" d="M0 14h31v1H0z" />
        <path fill="#b34eb4" d="M3 18h25v2H3z" />
      </svg>
    )
  }

  return (
    <svg className={`pixel-icon ${className}`} viewBox="0 0 16 16" fill="currentColor" aria-hidden="true" shapeRendering="crispEdges">
      <path d={paths[name]} fillRule="evenodd" />
    </svg>
  )
}
