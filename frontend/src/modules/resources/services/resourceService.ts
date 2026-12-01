import { httpClient } from '@/shared/api/httpClient'
import type { Resource, ResourcePayload } from '../types'

export const resourceService = {
  list: () => httpClient.get<Resource[]>('/resources'),
  create: (payload: ResourcePayload) => httpClient.post<Resource>('/resources', payload),
  update: (id: string, payload: ResourcePayload) => httpClient.put<Resource>(`/resources/${id}`, payload),
}
