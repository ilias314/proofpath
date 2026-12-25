import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { PageHeader } from '../../components/ui/PageHeader'
import { ErrorNotice } from '../../components/ui/Notice'
import { button, control, heading, panel } from '../../components/ui/styles'
import { getJson, sendJson } from '../../lib/api'
import { aiSchema } from '../../lib/schemas'
import { isTheme, saveTheme, storedTheme, themes } from '../../lib/theme'


const usd = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' })

export function SettingsPage() {
  const [theme, setTheme] = useState(storedTheme)
  const budget = useQuery({
    queryKey: ['ai', 'budget'],
    queryFn: () => getJson('/api/ai/budget', aiSchema),
  })
  const [cap, setCap] = useState('')
  const queryClient = useQueryClient()
  const changeCap = useMutation({
    mutationFn: () =>
      sendJson('PUT', '/api/ai/budget', aiSchema, { monthlyCapUsd: Number(cap) }),
    onSuccess: (next) => {
      queryClient.setQueryData(['ai', 'budget'], next)
      setCap('')
    },
  })

  return (
    <>
      <PageHeader title="Settings" />

      <div className="grid items-start gap-4 lg:grid-cols-2">
      <section className={panel} aria-labelledby="spend-heading">
        <h2 id="spend-heading" className={`${heading} mb-4`}>
          AI
        </h2>
        {budget.isPending && <p className="text-muted">Loading…</p>}
        {budget.isError && (
          <div role="alert">
            <p className="mb-2 text-danger">The monthly cap could not be loaded.</p>
            <button type="button" className={button} onClick={() => void budget.refetch()}>
              Retry
            </button>
          </div>
        )}
        {budget.isSuccess && budget.data.provider === 'ollama' && (
          <p>
            Postings are analysed on your computer by <strong>{budget.data.model}</strong> through
            Ollama. It is free, and nothing leaves your machine.
          </p>
        )}
        {budget.isSuccess && budget.data.provider === 'anthropic' && (
          <>
            <dl className="mb-4 flex flex-wrap gap-x-12 gap-y-3">
              {[
                ['Spent this month', budget.data.spentThisMonthUsd],
                ['Monthly cap', budget.data.monthlyCapUsd],
              ].map(([label, value]) => (
                <div key={label}>
                  <dt className="text-muted">{label}</dt>
                  <dd className="text-3xl font-semibold tracking-tight tabular-nums">
                    {usd.format(Number(value))}
                  </dd>
                </div>
              ))}
            </dl>
            <p className={budget.data.ready ? 'text-muted' : 'text-warning'}>
              {budget.data.ready
                ? 'An API key is set. Analysis uses the paid Claude API.'
                : 'No API key. Add ANTHROPIC_API_KEY to .env and restart to use AI analysis.'}
            </p>
            <form
              className="mt-3 flex flex-wrap items-end gap-2"
              onSubmit={(event) => {
                event.preventDefault()
                changeCap.mutate()
              }}
            >
              <label className="flex flex-col gap-1">
                New cap in USD
                <input
                  type="number"
                  min="0"
                  max="1000"
                  step="0.01"
                  required
                  className={`${control} w-32`}
                  value={cap}
                  onChange={(event) => {
                    setCap(event.target.value)
                  }}
                />
              </label>
              <button type="submit" className={button} disabled={cap === '' || changeCap.isPending}>
                Save cap
              </button>
            </form>
            <ErrorNotice error={changeCap.error} />
          </>
        )}
      </section>

      <section className={panel} aria-labelledby="appearance-heading">
        <h2 id="appearance-heading" className={`${heading} mb-4`}>
          Appearance
        </h2>
        <label className="flex items-center gap-3">
          Theme
          <select
            className={`${control} capitalize`}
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
      </div>
    </>
  )
}
