export const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '')

const TOKEN_KEY = 'rota-viva-access-token'

export const authToken = {
  get: () => typeof sessionStorage === 'undefined' ? null : sessionStorage.getItem(TOKEN_KEY),
  set: (token: string) => { if (typeof sessionStorage !== 'undefined') sessionStorage.setItem(TOKEN_KEY, token) },
  clear: () => { if (typeof sessionStorage !== 'undefined') sessionStorage.removeItem(TOKEN_KEY) },
}

export class ApiError extends Error {
  constructor(message: string, readonly status: number, readonly code?: string, readonly details: Record<string, string> = {}) {
    super(message)
    this.name = 'ApiError'
  }
}

export async function apiRequest<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  const token = authToken.get()
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (init.body && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json')
  let response: Response
  try {
    response = await fetch(`${apiBaseUrl}${path}`, { ...init, headers })
  } catch {
    throw new ApiError('Não foi possível conectar à API. Verifique rede e CORS.', 0, 'NETWORK_ERROR')
  }
  if (response.status === 204) return undefined as T
  const body: unknown = await response.json().catch(() => undefined)
  if (!response.ok) {
    const error = body as { message?: string; code?: string; details?: Record<string, string> } | undefined
    throw new ApiError(error?.message || `A API respondeu com HTTP ${response.status}.`, response.status, error?.code, error?.details)
  }
  return body as T
}

export const idempotencyHeaders = (): HeadersInit => ({ 'Idempotency-Key': crypto.randomUUID() })
