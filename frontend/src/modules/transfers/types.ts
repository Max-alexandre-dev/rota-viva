import type { NeedPriority } from '@/modules/needs/types'

export type TransferStatus = 'PROPOSTA' | 'APROVADA' | 'REJEITADA' | 'CANCELADA'

export const TRANSFER_STATUSES: TransferStatus[] = ['PROPOSTA', 'APROVADA', 'REJEITADA', 'CANCELADA']

export const statusLabels: Record<TransferStatus, string> = {
  PROPOSTA: 'Proposta',
  APROVADA: 'Aprovada',
  REJEITADA: 'Rejeitada',
  CANCELADA: 'Cancelada',
}

export interface Transfer {
  id: string
  originCenterId: string
  destinationCenterId: string
  resourceId: string
  quantity: number
  status: TransferStatus
  reason: string
  createdAt: string
}

export interface TransferPayload {
  originCenterId: string
  destinationCenterId: string
  resourceId: string
  quantity: number
  reason: string
}

export interface TransferFilters {
  status?: TransferStatus | ''
  centerId?: string
  resourceId?: string
}

export interface TransferSuggestion {
  originCenterId: string
  destinationCenterId: string
  resourceId: string
  quantity: number
  destinationPriority: NeedPriority
  originOfferable: number
  destinationPlannableDeficit: number
  reason: string
}

export interface TransferEvent {
  id: string
  type: 'CRIADA' | 'APROVADA' | 'REJEITADA' | 'CANCELADA'
  operationId: string
  coordinatorId: number | null
  metadata: Record<string, unknown>
  createdAt: string
}
