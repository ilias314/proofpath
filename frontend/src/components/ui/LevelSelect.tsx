import { useSetLevel } from '../../lib/queries'
import { type Level, levelSchema } from '../../lib/schemas'
import { control } from './styles'

interface Props {
  slug: string
  name: string
  level: Level | null
}

/** Sets a level wherever a skill is shown, so there is no detour through another page. */
export function LevelSelect({ slug, name, level }: Props) {
  const setLevel = useSetLevel()
  return (
    <span className="inline-flex flex-col items-end">
      <select
        aria-label={`Level of ${name}`}
        className={`${control} w-44 ${level === null || level === 'CLAIMED' ? 'text-muted' : 'text-positive'}`}
        value={level ?? ''}
        disabled={setLevel.isPending}
        onChange={(event) => {
          const next = levelSchema.safeParse(event.target.value)
          setLevel.mutate({ slug, level: next.success ? next.data : null })
        }}
      >
        <option value="">Not yet</option>
        <option value="CLAIMED">○ Claimed</option>
        <option value="TESTED">◐ Tested</option>
        <option value="DEMONSTRATED">● Demonstrated</option>
      </select>
      {setLevel.isError && (
        <span role="alert" className="text-danger">
          {setLevel.error.message}
        </span>
      )}
    </span>
  )
}
