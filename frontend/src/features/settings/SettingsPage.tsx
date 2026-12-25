import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { z } from 'zod'
import { PageHeader } from '../../components/ui/PageHeader'
import { getJson } from '../../lib/api'
import { isTheme, saveTheme, storedTheme, themes } from '../../lib/theme'

const budgetSchema = z.object({ monthlyCapUsd: z.number().nonnegative() })

const usd = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' })

const panel = 'mb-4 max-w-xl rounded-[10px] border border-border bg-surface p-4'

export function SettingsPage() {
  const [theme, setTheme] = useState(storedTheme)
  const budget = useQuery({
    queryKey: ['ai', 'budget'],
    queryFn: () => getJson('/api/ai/budget', budgetSchema),
  })

  return (
    <>
      <PageHeader title="Settings" />

      <section className={panel} aria-labelledby="spend-heading">
        <h2 id="spend-heading" className="mb-2 text-base font-semibold">
          AI spend
        </h2>
        {budget.isPending && <p className="text-muted">Loading…</p>}
        {budget.isError && (
          <div role="alert">
            <p className="mb-2 text-danger">The monthly cap could not be loaded.</p>
            <button
              type="button"
              className="min-h-10 rounded-md border border-border px-3"
              onClick={() => void budget.refetch()}
            >
              Retry
            </button>
          </div>
        )}
        {budget.isSuccess && (
          <p>
            Monthly cap:{' '}
            <span className="font-semibold tabular-nums">
              {usd.format(budget.data.monthlyCapUsd)}
            </span>
          </p>
        )}
      </section>

      <section className={panel} aria-labelledby="appearance-heading">
        <h2 id="appearance-heading" className="mb-2 text-base font-semibold">
          Appearance
        </h2>
        <label className="flex items-center gap-3">
          Theme
          <select
            className="min-h-10 rounded-md border border-border bg-surface px-3 capitalize"
            value={theme}
            onChange={(event) => {
              const next = event.target.value
              if (isTheme(next)) {
                saveTheme(next)
                setTheme(next)
              }
            }}
          >
            {themes.map((option) => (
              <option key={option} value={option}>
                {option}
              </option>
            ))}
          </select>
        </label>
      </section>
    </>
  )
}
