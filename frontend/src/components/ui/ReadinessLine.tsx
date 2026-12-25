import type { Readiness } from '../../lib/schemas'

function counts(readiness: Readiness) {
  const unmapped = readiness.unmapped > 0 ? `, ${readiness.unmapped} not in the skill list` : ''
  return `${readiness.mustMet} of ${readiness.mustTotal} must-haves${unmapped}`
}

export function ReadinessLine({ readiness }: { readiness: Readiness }) {
  if (readiness.score === null) {
    return <span className="text-muted">No score yet</span>
  }
  return (
    <span className="tabular-nums">
      <span className="font-semibold">{readiness.score} %</span>
      <span className="text-muted"> ready, {counts(readiness)}</span>
    </span>
  )
}

/** The large version for the top of a posting. */
export function ReadinessScore({ readiness }: { readiness: Readiness }) {
  if (readiness.score === null) {
    return <p className="text-muted">No score yet. It appears once there are requirements.</p>
  }
  return (
    <p className="flex flex-wrap items-baseline gap-x-4 tabular-nums">
      <span className="text-6xl font-semibold tracking-tight md:text-7xl">{readiness.score} %</span>
      <span className="text-muted">ready, {counts(readiness)}</span>
    </p>
  )
}
