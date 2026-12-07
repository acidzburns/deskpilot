export type Role = 'USER' | 'AGENT' | 'ADMIN'
export type TicketStatus = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED'
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT'
export type Category = 'ACCOUNT_ACCESS' | 'NETWORK' | 'HARDWARE' | 'SOFTWARE' | 'OTHER'

export interface User {
  id: number
  name: string
  email: string
  role: Role
}

export interface Person {
  id: number
  name: string
}

export interface TicketSummary {
  id: number
  title: string
  status: TicketStatus
  priority: Priority
  category: Category
  requester: Person
  assignee: Person | null
  createdAt: string
  updatedAt: string
}

export interface Comment {
  id: number
  author: Person
  fromStaff: boolean
  body: string
  createdAt: string
}

export interface AiTriage {
  summary: string | null
  suggestedReply: string | null
  provider: string | null
}

export interface TicketDetail extends TicketSummary {
  description: string
  resolvedAt: string | null
  allowedNextStatuses: TicketStatus[]
  ai: AiTriage | null
  comments: Comment[]
}

export interface Dashboard {
  byStatus: Record<TicketStatus, number>
  openByCategory: Record<Category, number>
  openByPriority: Record<Priority, number>
  unassignedOpen: number
  openTotal: number
}

export interface AuthResponse {
  token: string
  user: User
}

export const isStaff = (user: User | null) => user?.role === 'AGENT' || user?.role === 'ADMIN'
