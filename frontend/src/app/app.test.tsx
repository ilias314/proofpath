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

describe('navigation', () => {
  it('starts on Today and moves between pages', async () => {
    renderAt('/')
    expect(screen.getByRole('heading', { name: 'Today' })).toBeInTheDocument()

    await userEvent.click(screen.getByRole('link', { name: 'Applications' }))

    expect(screen.getByRole('heading', { name: 'Applications' })).toBeInTheDocument()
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
