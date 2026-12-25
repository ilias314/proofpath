import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { LevelBadge } from '../../components/ui/LevelBadge'
import { ErrorNotice, Loading } from '../../components/ui/Notice'
import { PageHeader } from '../../components/ui/PageHeader'
import { ReadinessLine } from '../../components/ui/ReadinessLine'
import { heading, list, panel } from '../../components/ui/styles'
import { getJson } from '../../lib/api'
import { gapsSchema } from '../../lib/schemas'

export function GapsPage() {
  const gaps = useQuery({ queryKey: ['gaps'], queryFn: () => getJson('/api/gaps', gapsSchema) })

  return (
    <>
      <PageHeader
        title="Gaps"
        subtitle="What your target postings ask for that you have not shown."
      />
      {gaps.isPending && <Loading />}
      <ErrorNotice error={gaps.error} />
      {gaps.data && gaps.data.targets.length === 0 && (
        <p className="text-muted">
          No gaps to show.{' '}
          <Link to="/postings" className="text-accent">
            Mark a posting as a target
          </Link>{' '}
          first.
        </p>
      )}
      {gaps.data && gaps.data.targets.length > 0 && (
        <div>
          <ul className="mb-12 grid gap-4 md:grid-cols-2">
            {gaps.data.targets.map((target) => (
              <li key={target.id} className={panel}>
                <Link
                  to={`/postings/${target.id}`}
                  className="text-xl font-semibold tracking-tight hover:text-accent"
                >
                  {target.title ?? 'Untitled posting'}
                </Link>
                {target.company !== null && <span className="text-muted"> · {target.company}</span>}
                <div>
                  <ReadinessLine readiness={target.readiness} />
                </div>
              </li>
            ))}
          </ul>
          <h2 className={`${heading} mb-2`}>Not yet shown</h2>
          {gaps.data.skills.length === 0 && (
            <p className="text-muted">Every mapped requirement is tested or demonstrated.</p>
          )}
          <ul className={list}>
            {gaps.data.skills.map((gap) => (
              <li key={gap.skillSlug} className="flex flex-wrap justify-between gap-2 py-4">
                <span className="font-medium">{gap.skillName}</span>
                <span className="text-muted">
                  asked by {gap.postings} of {gaps.data.targets.length} ·{' '}
                  <LevelBadge level={gap.level} />
                </span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </>
  )
}
