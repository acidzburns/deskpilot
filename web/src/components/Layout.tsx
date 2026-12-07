import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../lib/useAuth'
import { isStaff } from '../lib/types'

const ROLE_LABEL = { USER: 'Requester', AGENT: 'Agent', ADMIN: 'Admin' } as const

function navClass({ isActive }: { isActive: boolean }) {
  return `rounded-md px-3 py-2 text-sm font-medium ${
    isActive ? 'bg-brand-50 text-brand-700' : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
  }`
}

export default function Layout() {
  const { user, logout } = useAuth()
  const staff = isStaff(user)

  return (
    <div className="min-h-screen">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-4 px-4 py-3">
          <div className="flex items-center gap-6">
            <NavLink to="/" className="flex items-center gap-2 font-semibold text-slate-900">
              <span className="grid h-8 w-8 place-items-center rounded-lg bg-brand-600 text-sm font-bold text-white">DP</span>
              DeskPilot
            </NavLink>
            <nav className="flex gap-1" aria-label="Main">
              {staff && <NavLink to="/dashboard" className={navClass}>Dashboard</NavLink>}
              <NavLink to="/tickets" end className={navClass}>{staff ? 'Ticket queue' : 'My tickets'}</NavLink>
              {!staff && <NavLink to="/tickets/new" className={navClass}>New ticket</NavLink>}
            </nav>
          </div>
          {user && (
            <div className="flex items-center gap-3 text-sm">
              <span className="hidden text-slate-600 sm:inline">
                {user.name} · <span className="text-slate-500">{ROLE_LABEL[user.role]}</span>
              </span>
              <button onClick={logout} className="rounded-md px-3 py-1.5 font-medium text-slate-600 hover:bg-slate-100">
                Log out
              </button>
            </div>
          )}
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-8">
        <Outlet />
      </main>
    </div>
  )
}
