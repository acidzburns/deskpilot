import type {
  AuthResponse, Category, Dashboard, Priority, TicketDetail, TicketStatus, TicketSummary, User,
} from './types'

const TOKEN_KEY = 'deskpilot.token'

export function getToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_KEY)
  } catch {
    return null
  }
}

export function setToken(token: string | null) {
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token)
    else localStorage.removeItem(TOKEN_KEY)
  } catch {
    // Storage can be unavailable (private mode); the session then lasts until the page is closed.
  }
}

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getToken()
  const response = await fetch(`/api${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  })
  if (!response.ok) {
    let message = `Request failed (${response.status})`
    try {
      const problem = await response.json()
      if (problem.detail) message = problem.detail
    } catch {
      // response had no JSON body
    }
    if (response.status === 401 && token) setToken(null)
    throw new ApiError(response.status, message)
  }
  return response.status === 204 ? (undefined as T) : response.json()
}

export interface TicketFilters {
  status?: TicketStatus
  priority?: Priority
  category?: Category
  assignedToMe?: boolean
  q?: string
}

export interface TicketUpdate {
  status?: TicketStatus
  priority?: Priority
  category?: Category
  assigneeId?: number
  unassign?: boolean
}

export const api = {
  login: (email: string, password: string) =>
    request<AuthResponse>('/auth/login', { method: 'POST', body: JSON.stringify({ email, password }) }),
  register: (name: string, email: string, password: string) =>
    request<AuthResponse>('/auth/register', { method: 'POST', body: JSON.stringify({ name, email, password }) }),
  me: () => request<User>('/auth/me'),

  tickets: (filters: TicketFilters = {}) => {
    const params = new URLSearchParams()
    Object.entries(filters).forEach(([key, value]) => {
      if (value !== undefined && value !== '' && value !== false) params.set(key, String(value))
    })
    const query = params.toString()
    return request<TicketSummary[]>(`/tickets${query ? `?${query}` : ''}`)
  },
  ticket: (id: number) => request<TicketDetail>(`/tickets/${id}`),
  createTicket: (title: string, description: string) =>
    request<TicketDetail>('/tickets', { method: 'POST', body: JSON.stringify({ title, description }) }),
  updateTicket: (id: number, update: TicketUpdate) =>
    request<TicketDetail>(`/tickets/${id}`, { method: 'PATCH', body: JSON.stringify(update) }),
  closeTicket: (id: number) => request<TicketDetail>(`/tickets/${id}/close`, { method: 'POST' }),
  comment: (id: number, body: string) =>
    request<TicketDetail>(`/tickets/${id}/comments`, { method: 'POST', body: JSON.stringify({ body }) }),
  retriage: (id: number) => request<TicketDetail>(`/tickets/${id}/retriage`, { method: 'POST' }),

  dashboard: () => request<Dashboard>('/dashboard'),
  staff: () => request<User[]>('/staff'),
}
