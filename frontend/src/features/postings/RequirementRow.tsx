import { useState } from 'react'
import { LevelBadge } from '../../components/ui/LevelBadge'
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
  onChange: (change: RequirementChange) => void
  onRemove: () => void
  onCreateSkill: (name: string) => void
}

export function RequirementRow({
  requirement,
  skills,
  busy,
  onChange,
  onRemove,
  onCreateSkill,
}: Props) {
  const [editing, setEditing] = useState(false)
  const ignored = requirement.status === 'IGNORED'
  const unknown = requirement.status === 'UNKNOWN'
  const name = requirement.skillName ?? requirement.rawText

  return (
    <li className="py-4">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <span className={ignored ? 'text-muted line-through' : 'font-medium'}>{name}</span>
        {unknown ? (
          <span className="text-warning">not in the catalog</span>
        ) : (
          !ignored && <LevelBadge level={requirement.level} />
        )}
      </div>
      {requirement.skillName !== null && requirement.skillName !== requirement.rawText && (
        <div className="text-muted">“{requirement.rawText}”</div>
      )}
      <div className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-2">
        <select
          aria-label={`Importance of ${name}`}
          className={control}
          disabled={busy}
          value={requirement.importance}
          onChange={(event) => {
            onChange({ importance: event.target.value === 'MUST' ? 'MUST' : 'NICE' })
          }}
        >
          <option value="MUST">must-have</option>
          <option value="NICE">nice-to-have</option>
        </select>
        {unknown || editing ? (
          <select
            aria-label={`Skill for ${requirement.rawText}`}
            className={control}
            disabled={busy}
            value={requirement.skillSlug ?? ''}
            onChange={(event) => {
              setEditing(false)
              onChange({ skillSlug: event.target.value })
            }}
          >
            <option value="" disabled>
              Choose a skill…
            </option>
            {skills.map((skill) => (
              <option key={skill.slug} value={skill.slug}>
                {skill.name}
              </option>
            ))}
          </select>
        ) : (
          <button
            type="button"
            className={linkButton}
            onClick={() => {
              setEditing(true)
            }}
          >
            Change skill
          </button>
        )}
        {unknown && (
          <button
            type="button"
            className={linkButton}
            disabled={busy || requirement.rawText.length > 40}
            onClick={() => {
              onCreateSkill(requirement.rawText)
            }}
          >
            Add as new skill
          </button>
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
        <button type="button" className={linkButton} disabled={busy} onClick={onRemove}>
          Remove
        </button>
      </div>
    </li>
  )
}
