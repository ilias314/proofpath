import type { Readiness } from '../../lib/schemas'

export function ReadinessLine({ readiness }: { readiness: Readiness }) {
  if (readiness.score === null) {
    return <span className="text-muted">No score yet</span>
  }
  return (
    <span className="tabular-nums">
      <span className="font-semibold">{readiness.score} %</span>
      <span className="text-muted">
        {' '}
        · {readiness.mustMet} of {readiness.mustTotal} must-haves · {readiness.demonstrated}{' '}
        demonstrated
        {readiness.unmapped > 0 && ` · ${readiness.unmapped} not mapped`}
      </span>
    </span>
  )
}

/** The large version for the top of a posting. */
export function ReadinessScore({ readiness }: { readiness: Readiness }) {
  if (readiness.score === null) {
    return <p className="text-muted">No score yet</p>
  }
  return (
    <div>
      <p className="text-6xl font-semibold tracking-tight tabular-nums md:text-7xl">
        {readiness.score}
        <span className="ml-1 text-3xl text-muted">%</span>
      </p>
      <p className="mt-1 text-muted">
        {readiness.mustMet} of {readiness.mustTotal} must-haves · {readiness.demonstrated}{' '}
        demonstrated
        {readiness.unmapped > 0 && ` · ${readiness.unmapped} not mapped`}
      </p>
    </div>
  )
}
