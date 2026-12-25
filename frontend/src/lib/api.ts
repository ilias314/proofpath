import { z } from 'zod'

export class ApiError extends Error {
  readonly code: string

  constructor(code: string, message: string) {
    super(message)
    this.name = 'ApiError'
    this.code = code
  }
}

const problemSchema = z.object({ code: z.string(), detail: z.string() })

/** The server sets the token in a cookie; writes must send it back in a header. */
function csrfToken(): string | undefined {
  const match = /(?:^|; )XSRF-TOKEN=([^;]*)/.exec(document.cookie)
  return match?.[1] === undefined ? undefined : decodeURIComponent(match[1])
}

async function request(path: string, method: string, body?: unknown): Promise<Response> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  const token = method === 'GET' ? undefined : csrfToken()
  if (token !== undefined) {
    headers['X-XSRF-TOKEN'] = token
  }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }
  const response = await fetch(path, {
    method,
    headers,
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
  })
  if (!response.ok) {
    const problem = problemSchema.safeParse(await response.json().catch(() => null))
    throw problem.success
      ? new ApiError(problem.data.code, problem.data.detail)
      : new ApiError('UNKNOWN', `The request failed with status ${response.status}.`)
  }
  return response
}

export async function getJson<T>(path: string, schema: z.ZodType<T>): Promise<T> {
  return schema.parse(await (await request(path, 'GET')).json())
}

export async function sendJson<T>(
  method: 'POST' | 'PUT' | 'PATCH' | 'DELETE',
  path: string,
  schema: z.ZodType<T>,
  body?: unknown,
): Promise<T> {
  return schema.parse(await (await request(path, method, body)).json())
}

/** For writes that answer with no content. */
export async function send(method: 'PUT' | 'DELETE', path: string, body?: unknown): Promise<void> {
  await request(path, method, body)
}
