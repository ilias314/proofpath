import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { z } from 'zod'
import { getJson, send } from './api'
import { gapsSchema, type Level, skillsSchema, summarySchema } from './schemas'

export function useSkills() {
  return useQuery({ queryKey: ['skills'], queryFn: () => getJson('/api/skills', skillsSchema) })
}

export function usePostings() {
  return useQuery({
    queryKey: ['postings'],
    queryFn: () => getJson('/api/postings', z.array(summarySchema)),
  })
}

export function useGaps() {
  return useQuery({ queryKey: ['gaps'], queryFn: () => getJson('/api/gaps', gapsSchema) })
}

/** A level changes scores and gaps everywhere, so everything is fetched again. */
export function useSetLevel() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ slug, level }: { slug: string; level: Level | null }) =>
      send('PUT', `/api/skills/${encodeURIComponent(slug)}/level`, { level }),
    onSuccess: () => queryClient.invalidateQueries(),
  })
}
