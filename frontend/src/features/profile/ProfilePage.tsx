import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { ErrorNotice, Loading } from '../../components/ui/Notice'
import { PageHeader } from '../../components/ui/PageHeader'
import { control, heading, list, panel } from '../../components/ui/styles'
import { getJson, send } from '../../lib/api'
import { levelSchema, type Skill, skillsSchema } from '../../lib/schemas'

export function ProfilePage() {
  const [filter, setFilter] = useState('')
  const queryClient = useQueryClient()
  const skills = useQuery({
    queryKey: ['skills'],
    queryFn: () => getJson('/api/skills', skillsSchema),
  })
  const setLevel = useMutation({
    mutationFn: (input: { slug: string; level: string | null }) =>
      send('PUT', `/api/skills/${encodeURIComponent(input.slug)}/level`, { level: input.level }),
    onSuccess: () => queryClient.invalidateQueries(),
  })

  const groups = new Map<string, Skill[]>()
  for (const skill of skills.data ?? []) {
    if (skill.name.toLowerCase().includes(filter.trim().toLowerCase())) {
      groups.set(skill.category, [...(groups.get(skill.category) ?? []), skill])
    }
  }

  return (
    <>
      <PageHeader
        title="Profile"
        subtitle="Set what you can do today. Only tested or demonstrated skills count towards readiness. Until quizzes and code reviews exist, these levels are your own statement."
      />
      <input
        type="search"
        aria-label="Filter skills"
        placeholder="Filter skills"
        className={`${control} mb-8 w-full max-w-sm`}
        value={filter}
        onChange={(event) => {
          setFilter(event.target.value)
        }}
      />
      {skills.isPending && <Loading />}
      <ErrorNotice error={skills.error} />
      <ErrorNotice error={setLevel.error} />
      <div className="grid items-start gap-4 md:grid-cols-2">
        {[...groups].map(([category, items]) => (
          <section key={category} className={panel}>
            <h2 className={`${heading} mb-2`}>{category}</h2>
            <ul className={list}>
              {items.map((skill) => (
                <li key={skill.slug} className="flex items-center justify-between gap-3 py-2">
                  <span>{skill.name}</span>
                  <select
                    aria-label={`Level of ${skill.name}`}
                    className={control}
                    value={skill.level ?? ''}
                    onChange={(event) => {
                      const level = levelSchema.safeParse(event.target.value)
                      setLevel.mutate({
                        slug: skill.slug,
                        level: level.success ? level.data : null,
                      })
                    }}
                  >
                    <option value="">none</option>
                    <option value="CLAIMED">○ claimed</option>
                    <option value="TESTED">◐ tested</option>
                    <option value="DEMONSTRATED">● demonstrated</option>
                  </select>
                </li>
              ))}
            </ul>
          </section>
        ))}
      </div>
    </>
  )
}
