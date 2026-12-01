import { httpClient } from '@/shared/api/httpClient'
import type { Transfer, TransferEvent, TransferFilters, TransferPayload, TransferSuggestion } from '../types'

const idempotent = { idempotent: true }

export const transferService = {
  list: (filters: TransferFilters = {}) => httpClient.get<Transfer[]>('/transfers', { ...filters }),
  events: (id: string) => httpClient.get<TransferEvent[]>(`/transfers/${id}/events`),
  create: (payload: TransferPayload) => httpClient.post<Transfer>('/transfers', payload, idempotent),
  approve: (id: string) => httpClient.post<Transfer>(`/transfers/${id}/approve`, undefined, idempotent),
  reject: (id: string, reason: string) => httpClient.post<Transfer>(`/transfers/${id}/reject`, { reason }, idempotent),
  cancel: (id: string, reason: string) => httpClient.post<Transfer>(`/transfers/${id}/cancel`, { reason }, idempotent),
  suggestions: async (resourceId?: string, maxSuggestions = 10) =>
    (await httpClient.post<{ suggestions: TransferSuggestion[] }>('/transfer-suggestions', { resourceId: resourceId || null, maxSuggestions })).suggestions,
}
