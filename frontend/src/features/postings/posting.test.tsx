import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import { routes } from '../../app/routes'
import { PostingSource } from './PostingSource'

const detail = {
  summary: {
    id: 'p1',
    title: 'Backend internship',
    company: 'Example GmbH',
    location: 'Berlin',
    status: 'SAVED',
    foundAt: '2026-12-25T10:00:00Z',
    analysed: false,
    readiness: { score: null, mustMet: 0, mustTotal: 0, demonstrated: 0, unmapped: 0 },
  },
  language: null,
  text: 'We need Java.',
  requirements: [],
  droppedTerms: [],
}

function renderPosting(analysis: () => Response) {
  const fetchMock = vi.fn((url: string, init?: RequestInit) => {
    if (init?.method === 'POST') {
      return Promise.resolve(analysis())
    }
    return Promise.resolve(Response.json(url === '/api/skills' ? [] : detail))
  })
  vi.stubGlobal('fetch', fetchMock)
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <RouterProvider router={createMemoryRouter(routes, { initialEntries: ['/postings/p1'] })} />
    </QueryClientProvider>,
  )
  return fetchMock
}

describe('posting page', () => {
  it('sends the CSRF token and explains a failed analysis without losing the text', async () => {
    document.cookie = 'XSRF-TOKEN=token-1'
    const fetchMock = renderPosting(() =>
      Response.json({ code: 'AI_KEY_MISSING', detail: 'No API key is set.' }, { status: 409 }),
    )

    await userEvent.click(await screen.findByRole('button', { name: 'Analyse with AI' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('No API key is set.')
    expect(screen.getByText('We need Java.')).toBeInTheDocument()
    const post = fetchMock.mock.calls.find(([, init]) => init?.method === 'POST')
    expect(post?.[1]?.headers).toMatchObject({ 'X-XSRF-TOKEN': 'token-1' })
  })
})

describe('adding a posting', () => {
  it('saves, analyses and opens it, keeping the reason when analysis fails', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((url: string, init?: RequestInit) => {
        if (url.endsWith('/analysis')) {
          return Promise.resolve(
            Response.json({ code: 'AI_UNAVAILABLE', detail: 'Ollama did not answer.' }, { status: 502 }),
          )
        }
        if (init?.method === 'POST') {
          return Promise.resolve(Response.json({ id: 'p1' }, { status: 201 }))
        }
        return Promise.resolve(Response.json(url === '/api/postings/p1' ? detail : []))
      }),
    )
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
    render(
      <QueryClientProvider client={client}>
        <RouterProvider router={createMemoryRouter(routes, { initialEntries: ['/postings'] })} />
      </QueryClientProvider>,
    )

    await userEvent.type(screen.getByLabelText('New posting'), 'Java '.repeat(12))
    await userEvent.click(screen.getByRole('button', { name: 'Add and analyse' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Ollama did not answer.')
    expect(screen.getByRole('heading', { name: 'Backend internship' })).toBeInTheDocument()
  })
})

describe('posting source', () => {
  it('highlights quotes across line breaks and treats markup as text', () => {
    const { container } = render(
      <PostingSource text={'C++ and Spring\nBoot <b>bold</b>'} quotes={['Spring Boot', 'C++']} />,
    )

    expect([...container.querySelectorAll('mark')].map((mark) => mark.textContent)).toEqual([
      'C++',
      'Spring\nBoot',
    ])
    expect(container.querySelector('b')).toBeNull()
  })
})
