import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { CategoryLabel, PriorityLabel, StatusBadge } from '../components/Badges'
import { card, inputClass, primaryButton } from '../components/ui'
import { api, type TicketFilters } from '../lib/api'
import { useAuth } from '../lib/useAuth'
import { CATEGORIES, CATEGORY_LABEL, PRIORITIES, PRIORITY_LABEL, STATUSES, STATUS_LABEL, timeAgo } from '../lib/format'
import { isStaff, type Category, type Priority, type TicketStatus, type TicketSummary } from '../lib/types'

export default function TicketsPage() {
  const { user } = useAuth()
  const staff = isStaff(user)
  const [filters, setFilters] = useState<TicketFilters>({})
  const [tickets, setTickets] = useState<TicketSummary[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    const timer = setTimeout(() => {
      api.tickets(filters)
        .then((result) => { if (!cancelled) { setTickets(result); setError(null) } })
        .catch((e) => { if (!cancelled) setError(e.message) })
    }, 200)
    return () => { cancelled = true; clearTimeout(timer) }
  }, [filters])

  const update = (patch: Partial<TicketFilters>) => setFilters((current) => ({ ...current, ...patch }))

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold">{staff ? 'Ticket queue' : 'My tickets'}</h1>
          <p className="text-sm text-slate-500">
            {staff ? 'All tickets, newest first. The AI has already set each category and priority.' : 'Track the requests you have sent to IT.'}
          </p>
        </div>
        {!staff && <Link to="/tickets/new" className={primaryButton}>New ticket</Link>}
      </div>

      <div className={`${card} grid gap-3 p-4 sm:grid-cols-2 lg:grid-cols-5`}>
        <input
          aria-label="Search by title"
          placeholder="Search by title…"
          className={`${inputClass} lg:col-span-2`}
          onChange={(e) => update({ q: e.target.value || undefined })}
        />
        <select aria-label="Status" className={inputClass} onChange={(e) => update({ status: (e.target.value || undefined) as TicketStatus | undefined })}>
          <option value="">All statuses</option>
          {STATUSES.map((s) => <option key={s} value={s}>{STATUS_LABEL[s]}</option>)}
        </select>
        <select aria-label="Priority" className={inputClass} onChange={(e) => update({ priority: (e.target.value || undefined) as Priority | undefined })}>
          <option value="">All priorities</option>
          {PRIORITIES.map((p) => <option key={p} value={p}>{PRIORITY_LABEL[p]}</option>)}
        </select>
        <select aria-label="Category" className={inputClass} onChange={(e) => update({ category: (e.target.value || undefined) as Category | undefined })}>
          <option value="">All categories</option>
          {CATEGORIES.map((c) => <option key={c} value={c}>{CATEGORY_LABEL[c]}</option>)}
        </select>
        {staff && (
          <label className="flex items-center gap-2 text-sm text-slate-600">
            <input type="checkbox" className="h-4 w-4 rounded border-slate-300" onChange={(e) => update({ assignedToMe: e.target.checked })} />
            Assigned to me
          </label>
        )}
      </div>

      {error && <p role="alert" className="text-sm text-red-600">{error}</p>}
      {tickets === null && !error && <p className="text-sm text-slate-500">Loading tickets…</p>}
      {tickets?.length === 0 && (
        <div className={`${card} p-10 text-center text-sm text-slate-500`}>No tickets match these filters.</div>
      )}
      {tickets && tickets.length > 0 && (
        <div className={`${card} overflow-hidden`}>
          <table className="min-w-full divide-y divide-slate-200 text-left">
            <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Ticket</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Priority</th>
                <th className="hidden px-4 py-3 md:table-cell">Category</th>
                {staff && <th className="hidden px-4 py-3 lg:table-cell">Assignee</th>}
                <th className="hidden px-4 py-3 sm:table-cell">Updated</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {tickets.map((t) => (
                <tr key={t.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3">
                    <Link to={`/tickets/${t.id}`} className="font-medium text-slate-900 hover:text-brand-600">
                      #{t.id} {t.title}
                    </Link>
                    {staff && <p className="text-xs text-slate-500">from {t.requester.name}</p>}
                  </td>
                  <td className="px-4 py-3"><StatusBadge status={t.status} /></td>
                  <td className="px-4 py-3"><PriorityLabel priority={t.priority} /></td>
                  <td className="hidden px-4 py-3 md:table-cell"><CategoryLabel category={t.category} /></td>
                  {staff && (
                    <td className="hidden px-4 py-3 text-sm text-slate-600 lg:table-cell">
                      {t.assignee?.name ?? <span className="text-slate-400">Unassigned</span>}
                    </td>
                  )}
                  <td className="hidden px-4 py-3 text-sm text-slate-500 sm:table-cell">{timeAgo(t.updatedAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
