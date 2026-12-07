import { CATEGORY_LABEL, PRIORITY_LABEL, STATUS_LABEL } from '../lib/format'
import type { Category, Priority, TicketStatus } from '../lib/types'

const STATUS_STYLE: Record<TicketStatus, string> = {
  OPEN: 'bg-sky-50 text-sky-700 ring-sky-200',
  IN_PROGRESS: 'bg-amber-50 text-amber-800 ring-amber-200',
  RESOLVED: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  CLOSED: 'bg-slate-100 text-slate-600 ring-slate-200',
}

const PRIORITY_STYLE: Record<Priority, string> = {
  LOW: 'text-slate-500',
  MEDIUM: 'text-slate-700',
  HIGH: 'text-orange-600',
  URGENT: 'text-red-600',
}

const PRIORITY_DOT: Record<Priority, string> = {
  LOW: 'bg-slate-300',
  MEDIUM: 'bg-slate-500',
  HIGH: 'bg-orange-500',
  URGENT: 'bg-red-600',
}

export function StatusBadge({ status }: { status: TicketStatus }) {
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${STATUS_STYLE[status]}`}>
      {STATUS_LABEL[status]}
    </span>
  )
}

export function PriorityLabel({ priority }: { priority: Priority }) {
  return (
    <span className={`inline-flex items-center gap-1.5 text-sm font-medium ${PRIORITY_STYLE[priority]}`}>
      <span className={`h-2 w-2 rounded-full ${PRIORITY_DOT[priority]}`} aria-hidden="true" />
      {PRIORITY_LABEL[priority]}
    </span>
  )
}

export function CategoryLabel({ category }: { category: Category }) {
  return <span className="text-sm text-slate-600">{CATEGORY_LABEL[category]}</span>
}
