export type NeedPriority = 'ALTA' | 'MEDIA' | 'BAIXA'

export const NEED_PRIORITIES: NeedPriority[] = ['ALTA', 'MEDIA', 'BAIXA']

export const priorityLabels: Record<NeedPriority, string> = { ALTA: 'Alta', MEDIA: 'Média', BAIXA: 'Baixa' }

export interface NeedIndicators {
  onHand: number
  reserved: number
  committedIncoming: number
  offerable: number
  physicalDeficit: number
  plannableDeficit: number
  belowMinimumReserve: boolean
}

export interface Need {
  id: string
  centerId: string
  resourceId: string
  target: number
  minimumReserve: number
  priority: NeedPriority
  updatedAt: string
  indicators: NeedIndicators
}

export interface NeedUpdatePayload {
  target: number
  minimumReserve: number
  priority: NeedPriority
}

export interface NeedCreatePayload extends NeedUpdatePayload {
  centerId: string
  resourceId: string
}

export interface NeedFilters {
  centerId?: string
  resourceId?: string
}
