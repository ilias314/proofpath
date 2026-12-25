import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { z } from 'zod'
import { ErrorNotice, Loading } from '../../components/ui/Notice'
import { PageHeader } from '../../components/ui/PageHeader'
import { ReadinessLine } from '../../components/ui/ReadinessLine'
import { list, panel, primaryButton } from '../../components/ui/styles'
import { getJson, sendJson } from '../../lib/api'
import { summarySchema } from '../../lib/schemas'

const MIN_LENGTH = 50
const MAX_LENGTH = 20_000

export function PostingsPage() {
  const [text, setText] = useState('')
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const postings = useQuery({
    queryKey: ['postings'],
    queryFn: () => getJson('/api/postings', z.array(summarySchema)),
  })
  const save = useMutation({
    mutationFn: () => sendJson('POST', '/api/postings', z.object({ id: z.string() }), { text }),
    onSuccess: async ({ id }) => {
      await queryClient.invalidateQueries({ queryKey: ['postings'] })
      await navigate(`/postings/${id}`)
    },
  })

  return (
    <>
      <PageHeader
        title="Postings"
        subtitle="Paste a job or internship posting to see how much of it you can show."
      />

      <form
        className={`${panel} mb-12`}
        onSubmit={(event) => {
          event.preventDefault()
          save.mutate()
        }}
      >
        <label htmlFor="posting-text" className="mb-3 block text-xl font-semibold tracking-tight">
          Paste a posting
        </label>
        <textarea
          id="posting-text"
          className="mb-4 block min-h-40 w-full rounded-xl bg-bg p-4"
          maxLength={MAX_LENGTH}
          value={text}
          onChange={(event) => {
            setText(event.target.value)
          }}
        />
        <button
          type="submit"
          className={primaryButton}
          disabled={text.trim().length < MIN_LENGTH || save.isPending}
        >
          Save posting
        </button>
        <ErrorNotice error={save.error} />
      </form>

      {postings.isPending && <Loading />}
      <ErrorNotice error={postings.error} />
      {postings.data?.length === 0 && <p className="text-muted">No postings yet.</p>}
      <ul className={list}>
        {postings.data?.map((posting) => (
          <li key={posting.id} className="py-5">
            <Link
              to={`/postings/${posting.id}`}
              className="text-xl font-semibold tracking-tight hover:text-accent"
            >
              {posting.title ?? 'Untitled posting'}
            </Link>
            <span className="text-muted">
              {posting.company !== null && ` · ${posting.company}`}
              {posting.location !== null && ` · ${posting.location}`}
              {posting.status === 'TARGET' && ' · target'}
              {posting.status === 'DISMISSED' && ' · dismissed'}
            </span>
            <div>
              {posting.analysed || posting.readiness.score !== null ? (
                <ReadinessLine readiness={posting.readiness} />
              ) : (
                <span className="text-muted">Not analysed yet</span>
              )}
            </div>
          </li>
        ))}
      </ul>
    </>
  )
}
