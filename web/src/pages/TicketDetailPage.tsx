import { useEffect, useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import AiPanel from '../components/AiPanel'
import { CategoryLabel, PriorityLabel, StatusBadge } from '../components/Badges'
import { card, inputClass, primaryButton, secondaryButton } from '../components/ui'
import { api, type TicketUpdate } from '../lib/api'
import { useAuth } from '../lib/useAuth'
import { actionLabel, CATEGORIES, CATEGORY_LABEL, PRIORITIES, PRIORITY_LABEL, timeAgo } from '../lib/format'
import { isStaff, type Category, type Priority, type TicketDetail, type User } from '../lib/types'

export default function TicketDetailPage() {
  const { id } = useParams()
  const ticketId = Number(id)
  const { user } = useAuth()
  const staff = isStaff(user)

  const [ticket, setTicket] = useState<TicketDetail | null>(null)
  const [agents, setAgents] = useState<User[]>([])
  const [reply, setReply] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    api.ticket(ticketId).then(setTicket).catch((e) => setError(e.message))
    if (staff) api.staff().then(setAgents).catch(() => setAgents([]))
  }, [ticketId, staff])

  async function run(action: () => Promise<TicketDetail>) {
    setBusy(true)
    setError(null)
    try {
      setTicket(await action())
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Something went wrong.')
    } finally {
      setBusy(false)
    }
  }

  const update = (change: TicketUpdate) => run(() => api.updateTicket(ticketId, change))

  async function sendReply(event: FormEvent) {
    event.preventDefault()
    if (!reply.trim()) return
    await run(() => api.comment(ticketId, reply))
    setReply('')
  }

  if (error && !ticket) {
    return (
      <div className="space-y-3">
        <p role="alert" className="text-red-600">{error}</p>
        <Link to="/tickets" className="text-sm font-medium text-brand-600 hover:underline">← Back to tickets</Link>
      </div>
    )
  }
  if (!ticket) return <p className="text-sm text-slate-500">Loading ticket…</p>

  const closed = ticket.status === 'CLOSED'
  const canCloseOwn = !staff && ticket.status === 'RESOLVED'

  return (
    <div className="space-y-6">
      <Link to="/tickets" className="text-sm font-medium text-brand-600 hover:underline">← Back to tickets</Link>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <article className={`${card} p-6`}>
            <div className="flex flex-wrap items-center gap-3">
              <StatusBadge status={ticket.status} />
              <PriorityLabel priority={ticket.priority} />
              <span className="text-slate-300">·</span>
              <CategoryLabel category={ticket.category} />
            </div>
            <h1 className="mt-3 text-2xl font-semibold">#{ticket.id} {ticket.title}</h1>
            <p className="mt-1 text-sm text-slate-500">
              Opened by {ticket.requester.name} · {timeAgo(ticket.createdAt)}
            </p>
            <p className="mt-4 whitespace-pre-line text-slate-700">{ticket.description}</p>
          </article>

          <section className={`${card} p-6`} aria-label="Conversation">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">Conversation</h2>
            {ticket.comments.length === 0 && <p className="mt-3 text-sm text-slate-500">No replies yet.</p>}
            <ol className="mt-4 space-y-4">
              {ticket.comments.map((c) => (
                <li key={c.id} className={`rounded-lg p-4 ${c.fromStaff ? 'bg-brand-50' : 'bg-slate-50'}`}>
                  <p className="text-sm font-medium">
                    {c.author.name}
                    {c.fromStaff && <span className="ml-2 text-xs font-normal text-brand-700">IT Support</span>}
                    <span className="ml-2 text-xs font-normal text-slate-500">{timeAgo(c.createdAt)}</span>
                  </p>
                  <p className="mt-1 whitespace-pre-line text-sm text-slate-700">{c.body}</p>
                </li>
              ))}
            </ol>
            {!closed && (
              <form onSubmit={sendReply} className="mt-5 space-y-3">
                <label htmlFor="reply" className="sr-only">Your reply</label>
                <textarea
                  id="reply" rows={5} maxLength={4000} value={reply}
                  onChange={(e) => setReply(e.target.value)}
                  placeholder={staff ? 'Write a reply to the requester…' : 'Add more details…'}
                  className={inputClass}
                />
                <div className="flex justify-end">
                  <button type="submit" disabled={busy || !reply.trim()} className={primaryButton}>Send reply</button>
                </div>
              </form>
            )}
          </section>
        </div>

        <aside className="space-y-6">
          {error && <p role="alert" className="text-sm text-red-600">{error}</p>}

          {staff && ticket.ai && (
            <AiPanel
              ai={ticket.ai}
              busy={busy}
              onUseReply={(text) => setReply(text)}
              onRetriage={() => run(() => api.retriage(ticketId))}
            />
          )}

          {staff && (
            <section className={`${card} space-y-4 p-5`} aria-label="Manage ticket">
              <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">Manage</h2>
              {ticket.allowedNextStatuses.length > 0 && (
                <div className="flex flex-wrap gap-2">
                  {ticket.allowedNextStatuses.map((next) => (
                    <button
                      key={next} type="button" disabled={busy}
                      onClick={() => update({ status: next })}
                      className={next === 'RESOLVED' || next === 'IN_PROGRESS' ? primaryButton : secondaryButton}
                    >
                      {actionLabel(ticket.status, next)}
                    </button>
                  ))}
                </div>
              )}
              <div>
                <label htmlFor="assignee" className="mb-1 block text-sm font-medium">Assignee</label>
                <select
                  id="assignee" disabled={busy || closed} className={inputClass}
                  value={ticket.assignee?.id ?? ''}
                  onChange={(e) => update(e.target.value ? { assigneeId: Number(e.target.value) } : { unassign: true })}
                >
                  <option value="">Unassigned</option>
                  {agents.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
                </select>
              </div>
              <div>
                <label htmlFor="priority" className="mb-1 block text-sm font-medium">Priority</label>
                <select
                  id="priority" disabled={busy || closed} className={inputClass} value={ticket.priority}
                  onChange={(e) => update({ priority: e.target.value as Priority })}
                >
                  {PRIORITIES.map((p) => <option key={p} value={p}>{PRIORITY_LABEL[p]}</option>)}
                </select>
              </div>
              <div>
                <label htmlFor="category" className="mb-1 block text-sm font-medium">Category</label>
                <select
                  id="category" disabled={busy || closed} className={inputClass} value={ticket.category}
                  onChange={(e) => update({ category: e.target.value as Category })}
                >
                  {CATEGORIES.map((c) => <option key={c} value={c}>{CATEGORY_LABEL[c]}</option>)}
                </select>
              </div>
            </section>
          )}

          {!staff && (
            <section className={`${card} space-y-3 p-5 text-sm`}>
              <p className="text-slate-600">
                {ticket.assignee ? <>Assigned to <strong>{ticket.assignee.name}</strong>.</> : 'Waiting for an agent to pick this up.'}
              </p>
              {canCloseOwn && (
                <>
                  <p className="text-slate-600">IT marked this as resolved. Is everything working now?</p>
                  <button type="button" disabled={busy} onClick={() => run(() => api.closeTicket(ticketId))} className={primaryButton}>
                    Yes, close ticket
                  </button>
                </>
              )}
            </section>
          )}
        </aside>
      </div>
    </div>
  )
}
