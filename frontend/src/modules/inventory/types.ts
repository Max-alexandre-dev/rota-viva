export type MovementType = 'ENTRADA' | 'AJUSTE'

export const movementTypeLabels: Record<MovementType, string> = {
  ENTRADA: 'Entrada (doação/compra)',
  AJUSTE: 'Ajuste de contagem (+/−)',
}

export interface StockBalance {
  centerId: string
  resourceId: string
  onHand: number
  reserved: number
  available: number
}

export interface StockMovement {
  id: string
  centerId: string
  resourceId: string
  type: MovementType
  quantityDelta: number
  reason: string
  operationId: string
  coordinatorId: number | null
  createdAt: string
}

export interface StockMovementPayload {
  centerId: string
  resourceId: string
  type: MovementType
  quantity: number
  reason: string
}

export interface InventoryFilters {
  centerId?: string
  resourceId?: string
}

export interface MovementFilters extends InventoryFilters {
  type?: MovementType | ''
  page?: number
  size?: number
}
