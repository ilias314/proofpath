import { Link } from 'react-router'
import { ErrorNotice, Loading } from '../../components/ui/Notice'
import { ScoreBar } from '../../components/ui/Meter'
import { PageHeader } from '../../components/ui/PageHeader'
import { ReadinessLine } from '../../components/ui/ReadinessLine'
import { heading, panel, primaryButton } from '../../components/ui/styles'
import { useGaps, usePostings, useSkills } from '../../lib/queries'

/** Answers one question: what should I do next? */
export function HomePage() {
  const skills = useSkills()
  const postings = usePostings()
  const gaps = useGaps()

  if (skills.isPending || postings.isPending || gaps.isPending) {
    return <Loading />
  }
  if (skills.isError || postings.isError || gaps.isError) {
    return <ErrorNotice error={skills.error ?? postings.error ?? gaps.error} />
  }

  const steps = [
    {
      title: 'Add your skills',
      text: 'Pick what you can already do. It takes about two minutes.',
      done: skills.data.some((skill) => skill.level !== null),
      to: '/profile',
      action: 'Add skills',
    },
    {
      title: 'Add a posting',
      text: 'Paste an internship you would apply to.',
      done: postings.data.length > 0,
      to: '/postings',
      action: 'Add a posting',
    },
    {
      title: 'Choose a target',
      text: 'Open a posting and set it as a target to see what you are missing.',
      done: gaps.data.targets.length > 0,
      to: '/postings',
      action: 'Choose a posting',
    },
  ]
  const next = steps.find((step) => !step.done)

  if (next) {
    return (
      <>
        <PageHeader title="Get started" subtitle="Three steps to see what stands between you and an internship." />
        <ol className={`${panel} max-w-2xl divide-y divide-border/60`}>
          {steps.map((step, index) => (
            <li key={step.title} className="flex gap-4 py-5 first:pt-0 last:pb-0">
              <span
                aria-hidden="true"
                className={`flex size-8 shrink-0 items-center justify-center rounded-full font-semibold ${step.done ? 'bg-positive text-surface' : step === next ? 'bg-accent text-bg' : 'bg-text/8 text-muted'}`}
              >
                {step.done ? '✓' : index + 1}
              </span>
              <div>
                <h2 className={heading}>
                  {step.title}
                  {step.done && <span className="sr-only"> (done)</span>}
                </h2>
                <p className="text-muted">{step.text}</p>
                {step === next && (
                  <Link to={step.to} className={`${primaryButton} mt-3`}>
                    {step.action}
                  </Link>
                )}
              </div>
            </li>
          ))}
        </ol>
      </>
    )
  }

  return (
    <>
      <PageHeader title="Home" subtitle="Where you stand on your target postings." />
      <ul className="mb-10 grid gap-4 md:grid-cols-2">
        {gaps.data.targets.map((target) => (
          <li key={target.id} className={panel}>
            <Link to={`/postings/${target.id}`} className={`${heading} hover:text-accent`}>
              {target.title ?? 'Untitled posting'}
            </Link>
            <p className="mb-3">
              <ReadinessLine readiness={target.readiness} />
            </p>
            <ScoreBar score={target.readiness.score} />
          </li>
        ))}
      </ul>
      {gaps.data.skills.length > 0 ? (
        <>
          <h2 className={`${heading} mb-2`}>Work on next</h2>
          <p className="mb-4 text-muted">
            {gaps.data.skills
              .slice(0, 3)
              .map((gap) => gap.skillName)
              .join(', ')}
          </p>
          <Link to="/gaps" className={primaryButton}>
            See all gaps
          </Link>
        </>
      ) : (
        <p className="text-muted">You can show everything your targets ask for.</p>
      )}
    </>
  )
}
