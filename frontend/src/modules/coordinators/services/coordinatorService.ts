import { httpClient } from '@/shared/api/httpClient'
import type { Coordinator, CoordinatorPayload } from '../types'

export const coordinatorService = {
  me: () => httpClient.get<Coordinator>('/coordinators/me'),
  list: () => httpClient.get<Coordinator[]>('/coordinators'),
  update: (id: number, payload: CoordinatorPayload) => httpClient.put<Coordinator>(`/coordinators/${id}`, payload),
}
