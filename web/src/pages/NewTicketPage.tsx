import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { card, inputClass, primaryButton } from '../components/ui'
import { api } from '../lib/api'

export default function NewTicketPage() {
  const navigate = useNavigate()
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const ticket = await api.createTicket(title, description)
      navigate(`/tickets/${ticket.id}`)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not create the ticket.')
      setBusy(false)
    }
  }

  return (
    <div className="mx-auto max-w-2xl">
      <h1 className="text-2xl font-semibold">New ticket</h1>
      <p className="text-sm text-slate-500">Describe the problem. DeskPilot sorts it into the right category and priority for the IT team.</p>
      <form onSubmit={onSubmit} className={`${card} mt-6 space-y-4 p-6`}>
        <div>
          <label htmlFor="title" className="mb-1 block text-sm font-medium">Title</label>
          <input
            id="title" required minLength={5} maxLength={150} value={title}
            onChange={(e) => setTitle(e.target.value)} className={inputClass}
            placeholder="e.g. VPN keeps disconnecting"
          />
        </div>
        <div>
          <label htmlFor="description" className="mb-1 block text-sm font-medium">What is happening?</label>
          <textarea
            id="description" required minLength={10} maxLength={4000} rows={7} value={description}
            onChange={(e) => setDescription(e.target.value)} className={inputClass}
            placeholder="What were you doing, what did you expect, and what error do you see?"
          />
        </div>
        {error && <p role="alert" className="text-sm text-red-600">{error}</p>}
        <div className="flex justify-end">
          <button type="submit" disabled={busy} className={primaryButton}>{busy ? 'Sending…' : 'Submit ticket'}</button>
        </div>
      </form>
    </div>
  )
}
