import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { card, inputClass, primaryButton, secondaryButton } from '../components/ui'
import { DEMO_ACCOUNTS } from '../lib/demo'
import { useAuth } from '../lib/useAuth'

export default function LoginPage() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  if (user) return <Navigate to="/" replace />

  async function signIn(emailToUse: string, passwordToUse: string) {
    setBusy(true)
    setError(null)
    try {
      await login(emailToUse, passwordToUse)
      navigate('/')
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not log in.')
    } finally {
      setBusy(false)
    }
  }

  function onSubmit(event: FormEvent) {
    event.preventDefault()
    signIn(email, password)
  }

  return (
    <div className="grid min-h-screen place-items-center px-4">
      <div className="w-full max-w-sm">
        <div className="mb-6 text-center">
          <span className="inline-grid h-11 w-11 place-items-center rounded-xl bg-brand-600 font-bold text-white">DP</span>
          <h1 className="mt-3 text-2xl font-semibold">DeskPilot</h1>
          <p className="text-sm text-slate-500">IT helpdesk with AI triage</p>
        </div>
        <form onSubmit={onSubmit} className={`${card} space-y-4 p-6`}>
          <div>
            <label htmlFor="email" className="mb-1 block text-sm font-medium">Email</label>
            <input id="email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} className={inputClass} />
          </div>
          <div>
            <label htmlFor="password" className="mb-1 block text-sm font-medium">Password</label>
            <input id="password" type="password" required value={password} onChange={(e) => setPassword(e.target.value)} className={inputClass} />
          </div>
          {error && <p role="alert" className="text-sm text-red-600">{error}</p>}
          <button type="submit" disabled={busy} className={`${primaryButton} w-full`}>Log in</button>
          <p className="text-center text-sm text-slate-500">
            New here? <Link to="/register" className="font-medium text-brand-600 hover:underline">Create an account</Link>
          </p>
        </form>
        <div className="mt-4 rounded-xl border border-dashed border-slate-300 p-4">
          <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">Try a demo account</p>
          <div className="grid grid-cols-3 gap-2">
            {DEMO_ACCOUNTS.map((account) => (
              <button
                key={account.label}
                type="button"
                disabled={busy}
                onClick={() => signIn(account.email, account.password)}
                className={secondaryButton}
              >
                {account.label}
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  )
}
