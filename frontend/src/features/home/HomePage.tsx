import { Link } from 'react-router'
import { ErrorNotice, Loading } from '../../components/ui/Notice'
import { LevelSelect } from '../../components/ui/LevelSelect'
import { ScoreBar } from '../../components/ui/Meter'
import { PageHeader } from '../../components/ui/PageHeader'
import { ReadinessLine } from '../../components/ui/ReadinessLine'
import { heading, list, panel, primaryButton } from '../../components/ui/styles'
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
        {/* The steps happen in order, so they are drawn as one path with three stops. */}
        <ol className={`${panel} max-w-2xl`}>
          {steps.map((step, index) => (
            <li key={step.title} className="relative flex gap-5 pb-8 last:pb-0">
              {index < steps.length - 1 && (
                <span
                  aria-hidden="true"
                  className={`absolute top-11 bottom-0 left-5 w-0.5 ${step.done ? 'bg-positive' : 'bg-border'}`}
                />
              )}
              <span
                aria-hidden="true"
                className={`flex size-11 shrink-0 items-center justify-center rounded-full border-2 font-display text-lg font-bold ${step.done ? 'border-positive bg-positive text-surface' : step === next ? 'border-ink bg-mark text-ink' : 'border-border text-muted'}`}
              >
                {step.done ? '✓' : index + 1}
              </span>
              <div className="pt-1.5">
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
      <div className="grid items-start gap-4 lg:grid-cols-2">
        <ul className="grid gap-4">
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
        <section className={panel} aria-labelledby="next-heading">
          <h2 id="next-heading" className={`${heading} mb-2`}>
            Work on next
          </h2>
          {gaps.data.skills.length === 0 ? (
            <p className="text-muted">You can show everything your targets ask for.</p>
          ) : (
            <>
              <ul className={list}>
                {gaps.data.skills.slice(0, 5).map((gap) => (
                  <li key={gap.skillSlug} className="flex items-center justify-between gap-3 py-2">
                    <span className="font-medium">{gap.skillName}</span>
                    <LevelSelect slug={gap.skillSlug} name={gap.skillName} level={gap.level} />
                  </li>
                ))}
              </ul>
              <Link to="/gaps" className={`${primaryButton} mt-3`}>
                See all gaps
              </Link>
            </>
          )}
        </section>
      </div>
    </>
  )
}
