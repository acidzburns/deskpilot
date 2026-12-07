import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { card } from '../components/ui'
import { api } from '../lib/api'
import { CATEGORIES, CATEGORY_LABEL, PRIORITIES, PRIORITY_LABEL } from '../lib/format'
import type { Dashboard } from '../lib/types'

function Stat({ label, value, hint }: { label: string; value: number; hint?: string }) {
  return (
    <div className={`${card} p-5`}>
      <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{label}</p>
      <p className="mt-2 text-3xl font-semibold tabular-nums">{value}</p>
      {hint && <p className="mt-1 text-xs text-slate-500">{hint}</p>}
    </div>
  )
}

function BarList({ title, rows }: { title: string; rows: { label: string; value: number; color: string }[] }) {
  const max = Math.max(1, ...rows.map((r) => r.value))
  return (
    <section className={`${card} p-5`}>
      <h2 className="text-sm font-semibold">{title}</h2>
      <ul className="mt-4 space-y-3">
        {rows.map((r) => (
          <li key={r.label}>
            <div className="flex justify-between text-sm">
              <span className="text-slate-600">{r.label}</span>
              <span className="font-medium tabular-nums">{r.value}</span>
            </div>
            <div className="mt-1 h-2 rounded-full bg-slate-100">
              <div className={`h-2 rounded-full ${r.color}`} style={{ width: `${(r.value / max) * 100}%` }} />
            </div>
          </li>
        ))}
      </ul>
    </section>
  )
}

const PRIORITY_BAR = { LOW: 'bg-slate-300', MEDIUM: 'bg-slate-500', HIGH: 'bg-orange-500', URGENT: 'bg-red-600' } as const

export default function DashboardPage() {
  const [data, setData] = useState<Dashboard | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api.dashboard().then(setData).catch((e) => setError(e.message))
  }, [])

  if (error) return <p role="alert" className="text-red-600">{error}</p>
  if (!data) return <p className="text-sm text-slate-500">Loading dashboard…</p>

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold">Dashboard</h1>
          <p className="text-sm text-slate-500">What needs attention right now.</p>
        </div>
        <Link to="/tickets" className="text-sm font-medium text-brand-600 hover:underline">Open the queue →</Link>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Stat label="Open tickets" value={data.openTotal} hint="Not yet closed" />
        <Stat label="Unassigned" value={data.unassignedOpen} hint="New and waiting for an agent" />
        <Stat label="In progress" value={data.byStatus.IN_PROGRESS} />
        <Stat label="Urgent" value={data.openByPriority.URGENT} hint="Security issues and outages" />
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <BarList
          title="Open tickets by category"
          rows={CATEGORIES.map((c) => ({ label: CATEGORY_LABEL[c], value: data.openByCategory[c], color: 'bg-brand-500' }))}
        />
        <BarList
          title="Open tickets by priority"
          rows={[...PRIORITIES].reverse().map((p) => ({ label: PRIORITY_LABEL[p], value: data.openByPriority[p], color: PRIORITY_BAR[p] }))}
        />
      </div>
    </div>
  )
}
