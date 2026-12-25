import { z } from 'zod'

export const levelSchema = z.enum(['CLAIMED', 'TESTED', 'DEMONSTRATED'])
export type Level = z.infer<typeof levelSchema>

export const readinessSchema = z.object({
  score: z.number().nullable(),
  mustMet: z.number(),
  mustTotal: z.number(),
  demonstrated: z.number(),
  unmapped: z.number(),
})
export type Readiness = z.infer<typeof readinessSchema>

export const skillSchema = z.object({
  slug: z.string(),
  name: z.string(),
  category: z.string(),
  level: levelSchema.nullable(),
})
export type Skill = z.infer<typeof skillSchema>
export const skillsSchema = z.array(skillSchema)

const statusSchema = z.enum(['SAVED', 'TARGET', 'DISMISSED'])

export const summarySchema = z.object({
  id: z.string(),
  title: z.string().nullable(),
  company: z.string().nullable(),
  location: z.string().nullable(),
  status: statusSchema,
  foundAt: z.string(),
  analysed: z.boolean(),
  readiness: readinessSchema,
})

export const requirementSchema = z.object({
  id: z.string(),
  rawText: z.string(),
  skillSlug: z.string().nullable(),
  skillName: z.string().nullable(),
  importance: z.enum(['MUST', 'NICE']),
  status: z.enum(['MAPPED', 'UNKNOWN', 'IGNORED']),
  level: levelSchema.nullable(),
})
export type Requirement = z.infer<typeof requirementSchema>

export const detailSchema = z.object({
  summary: summarySchema,
  language: z.string().nullable(),
  text: z.string(),
  requirements: z.array(requirementSchema),
  droppedTerms: z.array(z.string()),
})
export type Detail = z.infer<typeof detailSchema>

export const gapsSchema = z.object({
  targets: z.array(
    z.object({
      id: z.string(),
      title: z.string().nullable(),
      company: z.string().nullable(),
      readiness: readinessSchema,
    }),
  ),
  skills: z.array(
    z.object({
      skillSlug: z.string(),
      skillName: z.string(),
      level: levelSchema.nullable(),
      postings: z.number(),
      weight: z.number(),
    }),
  ),
})

export const aiSchema = z.object({
  monthlyCapUsd: z.number().nonnegative(),
  spentThisMonthUsd: z.number().nonnegative(),
  provider: z.enum(['ollama', 'anthropic']),
  model: z.string(),
  ready: z.boolean(),
})
