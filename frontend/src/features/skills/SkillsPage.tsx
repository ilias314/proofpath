import { useState } from 'react'
import { LevelSelect } from '../../components/ui/LevelSelect'
import { ErrorNotice, Loading } from '../../components/ui/Notice'
import { PageHeader } from '../../components/ui/PageHeader'
import { button, control, heading, list, panel } from '../../components/ui/styles'
import { useSetLevel, useSkills } from '../../lib/queries'
import type { Skill } from '../../lib/schemas'

export function SkillsPage() {
  const [filter, setFilter] = useState('')
  const [addAs, setAddAs] = useState<'TESTED' | 'CLAIMED'>('TESTED')
  const skills = useSkills()
  const setLevel = useSetLevel()

  const mine = (skills.data ?? []).filter((skill) => skill.level !== null)
  const groups = new Map<string, Skill[]>()
  for (const skill of skills.data ?? []) {
    if (skill.level === null && skill.name.toLowerCase().includes(filter.trim().toLowerCase())) {
      groups.set(skill.category, [...(groups.get(skill.category) ?? []), skill])
    }
  }

  return (
    <>
      <PageHeader title="My skills" subtitle="Click a skill to add it." />
      {skills.isPending && <Loading />}
      <ErrorNotice error={skills.error} />
      <ErrorNotice error={setLevel.error} />

      <section className={`${panel} mb-4`} aria-labelledby="mine-heading">
        <h2 id="mine-heading" className={`${heading} mb-2`}>
          You have {mine.length}
        </h2>
        {mine.length === 0 ? (
          <p className="text-muted">Nothing yet. Add your first skill below.</p>
        ) : (
          <ul className="grid gap-x-10 md:grid-cols-2">
            {mine.map((skill) => (
              <li
                key={skill.slug}
                className="flex items-center justify-between gap-3 border-b border-border/60 py-2"
              >
                <span>{skill.name}</span>
                <LevelSelect slug={skill.slug} name={skill.name} level={skill.level} />
              </li>
            ))}
          </ul>
        )}
      </section>

      <section className={panel} aria-labelledby="add-heading">
        <h2 id="add-heading" className={`${heading} mb-4`}>
          Add skills
        </h2>
        <fieldset className="mb-4">
          <legend className="mb-2 text-muted">Add the ones I click as</legend>
          <div className="flex flex-wrap gap-x-6">
            {(
              [
                ['TESTED', 'I can do this (counts)'],
                ['CLAIMED', 'I have only tried it (does not count)'],
              ] as const
            ).map(([value, label]) => (
              <label key={value} className="flex min-h-11 cursor-pointer items-center gap-2">
                <input
                  type="radio"
                  name="add-as"
                  checked={addAs === value}
                  onChange={() => {
                    setAddAs(value)
                  }}
                />
                {label}
              </label>
            ))}
          </div>
        </fieldset>
        <input
          type="search"
          aria-label="Search skills"
          placeholder="Search skills, for example Java"
          className={`${control} mb-2 w-full max-w-sm`}
          value={filter}
          onChange={(event) => {
            setFilter(event.target.value)
          }}
        />
        {skills.data && groups.size === 0 && (
          <p className="text-muted">No skill left that matches.</p>
        )}
        <div className={list}>
          {[...groups].map(([category, items]) => (
            <div key={category} className="py-4">
              <h3 className="mb-2 font-semibold">{category}</h3>
              <ul className="flex flex-wrap gap-2">
                {items.map((skill) => (
                  <li key={skill.slug}>
                    <button
                      type="button"
                      className={button}
                      disabled={setLevel.isPending}
                      onClick={() => {
                        setLevel.mutate({ slug: skill.slug, level: addAs })
                      }}
                    >
                      <span aria-hidden="true" className="mr-1.5 text-muted">
                        +
                      </span>
                      {skill.name}
                    </button>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </div>
      </section>
    </>
  )
}
