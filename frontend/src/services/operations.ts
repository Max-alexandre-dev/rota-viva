import { apiRequest, idempotencyHeaders } from './api'

export interface Center { id: string; name: string; region: string; createdAt: string }
export interface Resource { id: string; name: string; unit: string; estimatedUnitWeightKg: number }
export type Priority = 'ALTA' | 'MEDIA' | 'BAIXA'
export interface Need { id: string; centerId: string; resourceId: string; target: number; minimumReserve: number; priority: Priority; updatedAt: string; indicators: { onHand: number; reserved: number; committedIncoming: number; offerable: number; physicalDeficit: number; plannableDeficit: number; belowMinimumReserve: boolean } }
export interface StockBalance { centerId: string; resourceId: string; onHand: number; reserved: number; available: number }
export interface StockMovement { id: string; centerId: string; resourceId: string; type: string; quantityDelta: number; reason: string; createdAt: string; balance?: StockBalance }
export interface Transfer { id: string; originCenterId: string; destinationCenterId: string; resourceId: string; quantity: number; status: string; reason: string; createdAt: string }

export const centersService = {
  list: () => apiRequest<Center[]>('/centers'),
  create: (input: Pick<Center, 'name' | 'region'>) => apiRequest<Center>('/centers', { method: 'POST', body: JSON.stringify(input) }),
}
export const resourcesService = {
  list: () => apiRequest<Resource[]>('/resources'),
  create: (input: Pick<Resource, 'name' | 'unit' | 'estimatedUnitWeightKg'>) => apiRequest<Resource>('/resources', { method: 'POST', body: JSON.stringify(input) }),
}
export const needsService = {
  list: () => apiRequest<Need[]>('/needs'),
  create: (input: Pick<Need, 'centerId' | 'resourceId' | 'target' | 'minimumReserve' | 'priority'>) => apiRequest<Need>('/needs', { method: 'POST', body: JSON.stringify(input) }),
  update: (id: string, input: Pick<Need, 'target' | 'minimumReserve' | 'priority'>) => apiRequest<Need>(`/needs/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(input) }),
}
export const inventoryService = {
  list: (centerId?: string, resourceId?: string) => {
    const query = new URLSearchParams()
    if (centerId) query.set('centerId', centerId)
    if (resourceId) query.set('resourceId', resourceId)
    return apiRequest<StockBalance[]>(`/inventory${query.size ? `?${query}` : ''}`)
  },
  movements: () => apiRequest<{ content: StockMovement[]; totalElements: number }>('/stock-movements?page=0&size=50'),
  addMovement: (input: { centerId: string; resourceId: string; type: string; quantity: number; reason: string }) => apiRequest<StockMovement>('/stock-movements', { method: 'POST', headers: idempotencyHeaders(), body: JSON.stringify(input) }),
}
export const transfersService = {
  list: () => apiRequest<Transfer[]>('/transfers'),
  create: (input: { originCenterId: string; destinationCenterId: string; resourceId: string; quantity: number; reason: string }) => apiRequest<Transfer>('/transfers', { method: 'POST', headers: idempotencyHeaders(), body: JSON.stringify(input) }),
  approve: (id: string) => apiRequest<Transfer>(`/transfers/${encodeURIComponent(id)}/approve`, { method: 'POST', headers: idempotencyHeaders() }),
  reject: (id: string, reason: string) => apiRequest<Transfer>(`/transfers/${encodeURIComponent(id)}/reject`, { method: 'POST', headers: idempotencyHeaders(), body: JSON.stringify({ reason }) }),
}
export const authService = {
  login: async (email: string, password: string) => {
    const result = await apiRequest<{ accessToken: string; coordinator: { name: string; email: string } }>('/coordinators/login', { method: 'POST', body: JSON.stringify({ email, password }) })
    return result
  },
}
