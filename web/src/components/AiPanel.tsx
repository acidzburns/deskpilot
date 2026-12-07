import type { AiTriage } from '../lib/types'

interface Props {
  ai: AiTriage
  onUseReply: (reply: string) => void
  onRetriage: () => void
  busy?: boolean
}

/** Shows agents what the AI suggested for a ticket, with a one-click way to use the draft reply. */
export default function AiPanel({ ai, onUseReply, onRetriage, busy = false }: Props) {
  const fallback = ai.provider?.includes('unavailable')
  return (
    <section className="rounded-xl border border-brand-100 bg-brand-50/60 p-5" aria-label="AI suggestion">
      <div className="flex items-center justify-between gap-2">
        <h2 className="flex items-center gap-2 text-sm font-semibold text-brand-700">
          <span aria-hidden="true">✨</span> AI triage
        </h2>
        <span className="text-xs text-slate-500" title="Which AI produced this suggestion">
          {fallback ? 'Rule-based (AI was unavailable)' : ai.provider === 'mock' ? 'Rule-based' : ai.provider}
        </span>
      </div>
      {ai.summary && <p className="mt-2 text-sm text-slate-700">{ai.summary}</p>}
      {ai.suggestedReply && (
        <>
          <h3 className="mt-4 text-xs font-semibold uppercase tracking-wide text-slate-500">Suggested reply</h3>
          <p className="mt-1 whitespace-pre-line rounded-lg bg-white p-3 text-sm text-slate-700 ring-1 ring-slate-200">
            {ai.suggestedReply}
          </p>
        </>
      )}
      <p className="mt-3 text-xs text-slate-500">Always review AI suggestions before sending.</p>
      <div className="mt-3 flex flex-wrap gap-2">
        {ai.suggestedReply && (
          <button
            type="button"
            onClick={() => onUseReply(ai.suggestedReply!)}
            className="rounded-md bg-brand-600 px-3 py-1.5 text-sm font-medium text-white hover:bg-brand-700"
          >
            Use as reply
          </button>
        )}
        <button
          type="button"
          onClick={onRetriage}
          disabled={busy}
          className="rounded-md px-3 py-1.5 text-sm font-medium text-brand-700 ring-1 ring-brand-100 hover:bg-white disabled:opacity-50"
        >
          Run AI again
        </button>
      </div>
    </section>
  )
}
