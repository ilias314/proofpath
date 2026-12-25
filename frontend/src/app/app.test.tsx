import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import { routes } from './routes'

function renderAt(path: string) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <RouterProvider router={createMemoryRouter(routes, { initialEntries: [path] })} />
    </QueryClientProvider>,
  )
}

function stubBudget(response: Response) {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(response))
}

function stubApi(levels: (string | null)[]) {
  const fetchMock = vi.fn((url: string, init?: RequestInit) => {
    if (init?.method === 'PUT') {
      return Promise.resolve(new Response(null, { status: 204 }))
    }
    if (url === '/api/skills') {
      return Promise.resolve(
        Response.json(
          levels.map((level) => ({ slug: 'java', name: 'Java', category: 'Languages', level })),
        ),
      )
    }
    return Promise.resolve(
      Response.json(url === '/api/gaps' ? { targets: [], skills: [] } : []),
    )
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

describe('home', () => {
  it('points a new user to the first step', async () => {
    stubApi([null])
    renderAt('/')

    expect(await screen.findByRole('link', { name: 'Add skills' })).toHaveAttribute(
      'href',
      '/profile',
    )
  })

  it('moves on once a skill is set', async () => {
    stubApi(['TESTED'])
    renderAt('/')

    expect(await screen.findByRole('link', { name: 'Add a posting' })).toBeInTheDocument()
  })
})

describe('skills', () => {
  it('adds a skill with one click, at the chosen level', async () => {
    const fetchMock = stubApi([null])
    renderAt('/profile')

    await userEvent.click(await screen.findByRole('button', { name: 'Java' }))

    const put = fetchMock.mock.calls.find(([, init]) => init?.method === 'PUT')
    expect(put?.[0]).toBe('/api/skills/java/level')
    expect(put?.[1]?.body).toBe('{"level":"TESTED"}')
  })
})

describe('settings', () => {
  it('shows the cap returned by the server', async () => {
    stubBudget(Response.json({ monthlyCapUsd: 15, spentThisMonthUsd: 0.25, provider: 'anthropic', model: 'm', ready: false }))
    renderAt('/settings')

    expect(await screen.findByText('$15.00')).toBeInTheDocument()
  })

  it('says so when the cap cannot be loaded', async () => {
    stubBudget(new Response(null, { status: 500 }))
    renderAt('/settings')

    expect(await screen.findByRole('alert')).toHaveTextContent('could not be loaded')
  })

  it('applies and remembers a manual theme', async () => {
    stubBudget(Response.json({ monthlyCapUsd: 15, spentThisMonthUsd: 0.25, provider: 'anthropic', model: 'm', ready: false }))
    renderAt('/settings')

    await userEvent.selectOptions(screen.getByRole('combobox', { name: 'Theme' }), 'dark')

    expect(document.documentElement.dataset.theme).toBe('dark')
    expect(localStorage.getItem('proofpath.theme')).toBe('dark')
  })
})
