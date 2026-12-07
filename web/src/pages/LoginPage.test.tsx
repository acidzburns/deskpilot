import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../lib/auth'
import LoginPage from './LoginPage'

function renderLogin() {
  return render(
    <MemoryRouter>
      <AuthProvider>
        <LoginPage />
      </AuthProvider>
    </MemoryRouter>,
  )
}

describe('LoginPage', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
    localStorage.clear()
  })

  it('logs in with a demo account', async () => {
    const fetchMock = vi.fn().mockImplementation(async () => new Response(JSON.stringify({
      token: 'abc', user: { id: 2, name: 'Daniel Lim', email: 'agent@deskpilot.dev', role: 'AGENT' },
    }), { status: 200 }))
    vi.stubGlobal('fetch', fetchMock)

    renderLogin()
    await userEvent.click(screen.getByRole('button', { name: 'Agent' }))

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/auth/login')
    expect(JSON.parse(options.body)).toEqual({ email: 'agent@deskpilot.dev', password: 'Agent@12345' })
  })

  it('shows the error message from the API', async () => {
    vi.stubGlobal('fetch', vi.fn().mockImplementation(async () => new Response(
      JSON.stringify({ detail: 'Wrong email or password.' }), { status: 401 })))

    renderLogin()
    await userEvent.type(screen.getByLabelText('Email'), 'someone@test.dev')
    await userEvent.type(screen.getByLabelText('Password'), 'nope12345')
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Wrong email or password.')
  })
})
