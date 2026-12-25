import type { Level } from '../../lib/schemas'

// Shape as well as label, so the level never depends on colour alone.
const badges: Record<Level, { symbol: string; label: string }> = {
  CLAIMED: { symbol: '○', label: 'claimed' },
  TESTED: { symbol: '◐', label: 'tested' },
  DEMONSTRATED: { symbol: '●', label: 'demonstrated' },
}

export function LevelBadge({ level }: { level: Level | null }) {
  if (level === null) {
    return <span className="text-muted">not yet shown</span>
  }
  return (
    <span className={level === 'CLAIMED' ? 'text-muted' : 'text-positive'}>
      <span aria-hidden="true">{badges[level].symbol} </span>
      {badges[level].label}
    </span>
  )
}
