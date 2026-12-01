import { httpClient } from '@/shared/api/httpClient'
import type { Page } from '@/shared/api/types'
import type { InventoryFilters, MovementFilters, StockBalance, StockMovement, StockMovementPayload } from '../types'

export const inventoryService = {
  balances: (filters: InventoryFilters = {}) => httpClient.get<StockBalance[]>('/inventory', { ...filters }),
  movements: (filters: MovementFilters = {}) => httpClient.get<Page<StockMovement>>('/stock-movements', { ...filters }),
  registerMovement: (payload: StockMovementPayload) =>
    httpClient.post<StockMovement>('/stock-movements', payload, { idempotent: true }),
}
