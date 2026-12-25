import type { Requirement } from '../../lib/schemas'

/** A plain bar for lists, where only the score is known. */
export function ScoreBar({ score }: { score: number | null }) {
  return (
    <div aria-hidden="true" className="h-1.5 overflow-hidden rounded-full bg-text/10">
      <div className="h-full rounded-full bg-positive" style={{ width: `${score ?? 0}%` }} />
    </div>
  )
}

/**
 * The score made visible: one segment per requirement, must-haves twice as wide because
 * they weigh twice as much. Filled means tested or demonstrated.
 */
export function RequirementMeter({ requirements }: { requirements: Requirement[] }) {
  const counted = requirements.filter((item) => item.status === 'MAPPED')
  if (counted.length === 0) {
    return null
  }
  const proven = (item: Requirement) => item.level === 'TESTED' || item.level === 'DEMONSTRATED'
  const ordered = [...counted].sort((a, b) => Number(proven(b)) - Number(proven(a)))
  return (
    <ul aria-label="Requirements you can show" className="flex gap-1">
      {ordered.map((item) => (
        <li
          key={item.id}
          title={item.skillName ?? item.rawText}
          className={`h-4 rounded-sm border-2 ${proven(item) ? 'border-positive bg-positive' : 'border-muted/40 bg-transparent'}`}
          style={{ flexGrow: item.importance === 'MUST' ? 2 : 1, flexBasis: 0 }}
        >
          <span className="sr-only">
            {item.skillName ?? item.rawText}: {proven(item) ? 'shown' : 'not yet shown'}
          </span>
        </li>
      ))}
    </ul>
  )
}
