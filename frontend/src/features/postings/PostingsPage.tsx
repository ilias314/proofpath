import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { z } from 'zod'
import { ScoreBar } from '../../components/ui/Meter'
import { ErrorNotice, Loading } from '../../components/ui/Notice'
import { PageHeader } from '../../components/ui/PageHeader'
import { ReadinessLine } from '../../components/ui/ReadinessLine'
import { heading, list, panel, primaryButton } from '../../components/ui/styles'
import { sendJson } from '../../lib/api'
import { usePostings } from '../../lib/queries'
import { detailSchema } from '../../lib/schemas'

const MIN_LENGTH = 50
const MAX_LENGTH = 20_000

export function PostingsPage() {
  const [text, setText] = useState('')
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const postings = usePostings()
  const add = useMutation({
    mutationFn: async () => {
      const { id } = await sendJson('POST', '/api/postings', z.object({ id: z.string() }), { text })
      // The text is saved first. A failed analysis is reported on the posting's own page.
      let notice: string | undefined
      try {
        await sendJson('POST', `/api/postings/${id}/analysis`, detailSchema)
      } catch (error) {
        notice = error instanceof Error ? error.message : 'The analysis failed.'
      }
      return { id, notice }
    },
    onSuccess: async ({ id, notice }) => {
      await queryClient.invalidateQueries()
      await navigate(`/postings/${id}`, { state: { notice } })
    },
  })
  const missing = MIN_LENGTH - text.trim().length

  return (
    <>
      <PageHeader title="Postings" subtitle="Paste a posting to see how ready you are for it." />

      <form
        className={`${panel} mb-10`}
        onSubmit={(event) => {
          event.preventDefault()
          add.mutate()
        }}
      >
        <label htmlFor="posting-text" className={`${heading} mb-3 block`}>
          New posting
        </label>
        <textarea
          id="posting-text"
          className="mb-3 block min-h-40 w-full rounded-xl bg-bg p-4"
          placeholder="Copy the whole job or internship text and paste it here"
          maxLength={MAX_LENGTH}
          value={text}
          onChange={(event) => {
            setText(event.target.value)
          }}
        />
        <div className="flex flex-wrap items-center gap-4">
          <button type="submit" className={primaryButton} disabled={missing > 0 || add.isPending}>
            {add.isPending ? 'Reading the posting…' : 'Add and analyse'}
          </button>
          <span role="status" className="text-muted">
            {add.isPending && 'This can take a minute the first time.'}
            {!add.isPending && text !== '' && missing > 0 && `${missing} more characters needed`}
          </span>
        </div>
        <ErrorNotice error={add.error} />
      </form>

      {postings.isPending && <Loading />}
      <ErrorNotice error={postings.error} />
      {postings.data && postings.data.length > 0 && (
        <ul className={`${panel} ${list}`}>
          {postings.data.map((posting) => (
            <li key={posting.id} className="first:[&>a]:pt-0 last:[&>a]:pb-0">
              <Link to={`/postings/${posting.id}`} className="group block py-4">
                <span className={`${heading} group-hover:text-accent`}>
                  {posting.title ?? 'Untitled posting'}
                </span>
                {posting.status !== 'SAVED' && (
                  <span className="ml-3 rounded-full bg-text/8 px-3 py-1 text-sm">
                    {posting.status === 'TARGET' ? 'Target' : 'Dismissed'}
                  </span>
                )}
                <span className="block text-muted">
                  {[posting.company, posting.location].filter(Boolean).join(', ')}
                </span>
                <span className="mb-2 block">
                  <ReadinessLine readiness={posting.readiness} />
                </span>
                <ScoreBar score={posting.readiness.score} />
              </Link>
            </li>
          ))}
        </ul>
      )}
    </>
  )
}
