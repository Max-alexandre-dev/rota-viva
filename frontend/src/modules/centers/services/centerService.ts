import { httpClient } from '@/shared/api/httpClient'
import type { Center, CenterPayload } from '../types'

export const centerService = {
  list: () => httpClient.get<Center[]>('/centers'),
  create: (payload: CenterPayload) => httpClient.post<Center>('/centers', payload),
  update: (id: string, payload: CenterPayload) => httpClient.put<Center>(`/centers/${id}`, payload),
}
