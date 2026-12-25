import { Link } from 'react-router'
import { LevelSelect } from '../../components/ui/LevelSelect'
import { ErrorNotice, Loading } from '../../components/ui/Notice'
import { PageHeader } from '../../components/ui/PageHeader'
import { panel, primaryButton } from '../../components/ui/styles'
import { useGaps } from '../../lib/queries'

export function GapsPage() {
  const gaps = useGaps()
  const targets = gaps.data?.targets.length ?? 0

  return (
    <>
      <PageHeader
        title="Gaps"
        subtitle="Skills your target postings ask for that you cannot show yet. The most wanted come first."
      />
      {gaps.isPending && <Loading />}
      <ErrorNotice error={gaps.error} />
      {gaps.data && targets === 0 && (
        <>
          <p className="mb-4 text-muted">Set a posting as a target to see your gaps.</p>
          <Link to="/postings" className={primaryButton}>
            Choose a posting
          </Link>
        </>
      )}
      {gaps.data && targets > 0 && gaps.data.skills.length === 0 && (
        <p className="text-muted">You can show everything your targets ask for.</p>
      )}
      {gaps.data && gaps.data.skills.length > 0 && (
        <ul className={`${panel} grid gap-x-8 lg:grid-cols-2`}>
          {gaps.data.skills.map((gap) => (
            <li
              key={gap.skillSlug}
              className="flex flex-wrap items-center justify-between gap-3 border-b border-border py-2"
            >
              <span>
                <span className="block font-medium">{gap.skillName}</span>
                <span className="text-muted">
                  Asked by {gap.postings} of {targets} {targets === 1 ? 'target' : 'targets'}
                </span>
              </span>
              <LevelSelect slug={gap.skillSlug} name={gap.skillName} level={gap.level} />
            </li>
          ))}
        </ul>
      )}
    </>
  )
}
