import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import { z } from 'zod'
import { ErrorNotice, Loading } from '../../components/ui/Notice'
import { PageHeader } from '../../components/ui/PageHeader'
import { ReadinessScore } from '../../components/ui/ReadinessLine'
import {
  button,
  control,
  heading,
  linkButton,
  list,
  panel,
  primaryButton,
} from '../../components/ui/styles'
import { getJson, send, sendJson } from '../../lib/api'
import { aiSchema, type Detail, detailSchema, skillsSchema } from '../../lib/schemas'
import { PostingSource } from './PostingSource'
import { type RequirementChange, RequirementRow } from './RequirementRow'

const createdSkillSchema = z.object({ slug: z.string(), name: z.string() })

export function PostingPage() {
  const { id = '' } = useParams()
  const url = `/api/postings/${encodeURIComponent(id)}`
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const posting = useQuery({
    queryKey: ['postings', id],
    queryFn: () => getJson(url, detailSchema),
  })
  const skills = useQuery({
    queryKey: ['skills'],
    queryFn: () => getJson('/api/skills', skillsSchema),
  })

  const ai = useQuery({
    queryKey: ['ai', 'budget'],
    queryFn: () => getJson('/api/ai/budget', aiSchema),
  })

  async function refresh(detail: Detail) {
    queryClient.setQueryData(['postings', id], detail)
    // Other postings, gaps and the skill list can all change with a correction.
    await queryClient.invalidateQueries()
  }

  const analyse = useMutation({
    mutationFn: () => sendJson('POST', `${url}/analysis`, detailSchema),
    onSuccess: refresh,
    // A failed call is still logged and may have cost money.
    onError: () => queryClient.invalidateQueries({ queryKey: ['ai'] }),
  })
  const update = useMutation({
    mutationFn: (status: Detail['summary']['status']) =>
      sendJson('PUT', url, detailSchema, {
        title: posting.data?.summary.title,
        company: posting.data?.summary.company,
        status,
      }),
    onSuccess: refresh,
  })
  const change = useMutation({
    mutationFn: (input: { requirementId: string; change: RequirementChange }) =>
      sendJson('PATCH', `${url}/requirements/${input.requirementId}`, detailSchema, input.change),
    onSuccess: refresh,
  })
  const remove = useMutation({
    mutationFn: (requirementId: string) =>
      sendJson('DELETE', `${url}/requirements/${requirementId}`, detailSchema),
    onSuccess: refresh,
  })
  const createSkill = useMutation({
    mutationFn: async (input: { requirementId: string; name: string }) => {
      const skill = await sendJson('POST', '/api/catalog/skills', createdSkillSchema, {
        name: input.name,
      })
      return sendJson('PATCH', `${url}/requirements/${input.requirementId}`, detailSchema, {
        skillSlug: skill.slug,
      })
    },
    onSuccess: refresh,
  })
  const add = useMutation({
    mutationFn: (input: { rawText: string; skillSlug: string; importance: 'MUST' }) =>
      sendJson('POST', `${url}/requirements`, detailSchema, input),
    onSuccess: refresh,
  })
  const destroy = useMutation({
    mutationFn: () => send('DELETE', url),
    onSuccess: async () => {
      await navigate('/postings')
      queryClient.removeQueries({ queryKey: ['postings', id] })
      await queryClient.invalidateQueries()
    },
  })

  const [newSkill, setNewSkill] = useState('')

  if (posting.isPending) {
    return <Loading />
  }
  if (posting.isError) {
    return <ErrorNotice error={posting.error} />
  }
  const { summary, requirements, text, droppedTerms } = posting.data
  const busy = change.isPending || remove.isPending || createSkill.isPending

  return (
    <>
      <PageHeader
        title={summary.title ?? 'Untitled posting'}
        subtitle={[summary.company, summary.location].filter(Boolean).join(' · ')}
      />
      <div className="mb-8">
        <ReadinessScore readiness={summary.readiness} />
      </div>

      <div className="mb-4 flex flex-wrap items-center gap-3">
        {!summary.analysed && (
          <button
            type="button"
            className={primaryButton}
            disabled={analyse.isPending}
            onClick={() => {
              analyse.mutate()
            }}
          >
            {analyse.isPending ? 'Analysing…' : 'Analyse with AI'}
          </button>
        )}
        <button
          type="button"
          className={button}
          aria-pressed={summary.status === 'TARGET'}
          onClick={() => {
            update.mutate(summary.status === 'TARGET' ? 'SAVED' : 'TARGET')
          }}
        >
          {summary.status === 'TARGET' ? '★ Target' : '☆ Mark as target'}
        </button>
        <button
          type="button"
          className={button}
          onClick={() => {
            update.mutate(summary.status === 'DISMISSED' ? 'SAVED' : 'DISMISSED')
          }}
        >
          {summary.status === 'DISMISSED' ? 'Undo dismiss' : 'Dismiss'}
        </button>
        <button
          type="button"
          className={`${linkButton} ml-auto text-danger`}
          onClick={() => {
            if (window.confirm('Delete this posting and its requirements?')) {
              destroy.mutate()
            }
          }}
        >
          Delete
        </button>
      </div>
      {!summary.analysed && (
        <p className="mb-4 max-w-prose text-muted">
          {ai.data?.provider === 'anthropic'
            ? 'Analysing sends this posting and the skill list to the Claude API. Your profile is not sent.'
            : 'Analysis runs on your computer. It is free and can take a minute the first time.'}
        </p>
      )}
      {[analyse, update, change, remove, createSkill, add, destroy].map((mutation, index) => (
        <ErrorNotice key={index} error={mutation.error} />
      ))}
      {droppedTerms.length > 0 && (
        <p className="mb-4 text-warning">
          Left out because the text does not contain them: {droppedTerms.join(', ')}
        </p>
      )}

      <div className="mt-10 grid items-start gap-4 lg:grid-cols-2">
        <section className={panel} aria-labelledby="requirements-heading">
          <h2 id="requirements-heading" className={heading}>
            Requirements
          </h2>
          {requirements.length === 0 && <p className="text-muted">None yet.</p>}
          <ul className={list}>
            {requirements.map((requirement) => (
              <RequirementRow
                key={requirement.id}
                requirement={requirement}
                skills={skills.data ?? []}
                busy={busy}
                onChange={(next) => {
                  change.mutate({ requirementId: requirement.id, change: next })
                }}
                onRemove={() => {
                  remove.mutate(requirement.id)
                }}
                onCreateSkill={(name) => {
                  createSkill.mutate({ requirementId: requirement.id, name })
                }}
              />
            ))}
          </ul>
          <label className="mt-4 flex flex-wrap items-center gap-3 border-t border-border/60 pt-4">
            Add by hand
            <select
              className={control}
              value={newSkill}
              disabled={add.isPending}
              onChange={(event) => {
                const skill = skills.data?.find((item) => item.slug === event.target.value)
                setNewSkill('')
                if (skill) {
                  add.mutate({ rawText: skill.name, skillSlug: skill.slug, importance: 'MUST' })
                }
              }}
            >
              <option value="">Choose a skill…</option>
              {skills.data?.map((skill) => (
                <option key={skill.slug} value={skill.slug}>
                  {skill.name}
                </option>
              ))}
            </select>
          </label>
        </section>

        <section className={panel} aria-labelledby="source-heading">
          <h2 id="source-heading" className={`${heading} mb-3`}>
            Original text
          </h2>
          <PostingSource text={text} quotes={requirements.map((item) => item.rawText)} />
        </section>
      </div>
    </>
  )
}
