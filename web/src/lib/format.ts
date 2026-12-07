import type { Category, Priority, TicketStatus } from './types'

export const STATUS_LABEL: Record<TicketStatus, string> = {
  OPEN: 'Open',
  IN_PROGRESS: 'In progress',
  RESOLVED: 'Resolved',
  CLOSED: 'Closed',
}

export const PRIORITY_LABEL: Record<Priority, string> = {
  LOW: 'Low',
  MEDIUM: 'Medium',
  HIGH: 'High',
  URGENT: 'Urgent',
}

export const CATEGORY_LABEL: Record<Category, string> = {
  ACCOUNT_ACCESS: 'Account & access',
  NETWORK: 'Network',
  HARDWARE: 'Hardware',
  SOFTWARE: 'Software',
  OTHER: 'Other',
}

/** Button text for moving a ticket to a status. */
export const STATUS_ACTION: Record<TicketStatus, string> = {
  OPEN: 'Move back to open',
  IN_PROGRESS: 'Start work',
  RESOLVED: 'Mark resolved',
  CLOSED: 'Close ticket',
}

export const STATUSES = Object.keys(STATUS_LABEL) as TicketStatus[]
export const PRIORITIES = Object.keys(PRIORITY_LABEL) as Priority[]
export const CATEGORIES = Object.keys(CATEGORY_LABEL) as Category[]

/** "Start work" when reopening a resolved ticket reads oddly, so it gets its own label. */
export function actionLabel(from: TicketStatus, to: TicketStatus): string {
  if (from === 'RESOLVED' && to === 'IN_PROGRESS') return 'Reopen'
  return STATUS_ACTION[to]
}

export function timeAgo(iso: string, now: Date = new Date()): string {
  const seconds = Math.max(0, Math.round((now.getTime() - new Date(iso).getTime()) / 1000))
  if (seconds < 60) return 'just now'
  const minutes = Math.round(seconds / 60)
  if (minutes < 60) return `${minutes} min ago`
  const hours = Math.round(minutes / 60)
  if (hours < 24) return `${hours} h ago`
  const days = Math.round(hours / 24)
  return `${days} day${days === 1 ? '' : 's'} ago`
}
