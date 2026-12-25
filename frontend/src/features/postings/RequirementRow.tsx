import { LevelSelect } from '../../components/ui/LevelSelect'
import { control, linkButton } from '../../components/ui/styles'
import type { Requirement, Skill } from '../../lib/schemas'

export interface RequirementChange {
  skillSlug?: string
  importance?: 'MUST' | 'NICE'
  ignored?: boolean
}

interface Props {
  requirement: Requirement
  skills: Skill[]
  busy: boolean
  editing: boolean
  onChange: (change: RequirementChange) => void
  onRemove: () => void
  onCreateSkill: (name: string) => void
}

/** Reading shows the skill and its level. Correcting what was extracted needs edit mode. */
export function RequirementRow({
  requirement,
  skills,
  busy,
  editing,
  onChange,
  onRemove,
  onCreateSkill,
}: Props) {
  const ignored = requirement.status === 'IGNORED'
  const unknown = requirement.status === 'UNKNOWN'
  const name = requirement.skillName ?? requirement.rawText

  return (
    <li className="py-3">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <span>
          <span className={ignored ? 'text-muted line-through' : 'font-medium'}>{name}</span>
        </span>
        {requirement.skillSlug !== null && !ignored && (
          <LevelSelect slug={requirement.skillSlug} name={name} level={requirement.level} />
        )}
      </div>
      {(editing || unknown) && (
        <div className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-2">
          <select
            aria-label={`Skill for ${requirement.rawText}`}
            className={control}
            disabled={busy}
            value={requirement.skillSlug ?? ''}
            onChange={(event) => {
              onChange({ skillSlug: event.target.value })
            }}
          >
            <option value="" disabled>
              Match to a skill…
            </option>
            {skills.map((skill) => (
              <option key={skill.slug} value={skill.slug}>
                {skill.name}
              </option>
            ))}
          </select>
          {unknown && requirement.rawText.length <= 40 && (
            <button
              type="button"
              className={linkButton}
              disabled={busy}
              onClick={() => {
                onCreateSkill(requirement.rawText)
              }}
            >
              Add as new skill
            </button>
          )}
          {editing && (
            <>
              <button
                type="button"
                className={linkButton}
                disabled={busy}
                onClick={() => {
                  onChange({ importance: requirement.importance === 'MUST' ? 'NICE' : 'MUST' })
                }}
              >
                {requirement.importance === 'MUST' ? 'Make nice-to-have' : 'Make must-have'}
              </button>
              <button type="button" className={linkButton} disabled={busy} onClick={onRemove}>
                Remove
              </button>
            </>
          )}
          <button
            type="button"
            className={linkButton}
            disabled={busy}
            onClick={() => {
              onChange({ ignored: !ignored })
            }}
          >
            {ignored ? 'Restore' : 'Ignore'}
          </button>
        </div>
      )}
    </li>
  )
}
