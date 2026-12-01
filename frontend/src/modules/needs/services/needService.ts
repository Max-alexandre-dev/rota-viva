import { httpClient } from '@/shared/api/httpClient'
import type { Need, NeedCreatePayload, NeedFilters, NeedUpdatePayload } from '../types'

export const needService = {
  list: (filters: NeedFilters = {}) => httpClient.get<Need[]>('/needs', { ...filters }),
  create: (payload: NeedCreatePayload) => httpClient.post<Need>('/needs', payload),
  update: (id: string, payload: NeedUpdatePayload) => httpClient.put<Need>(`/needs/${id}`, payload),
}
