import type { TransferStatus } from '@/modules/transfers/types'

export interface ResourceTotals {
  resourceId: string
  onHand: number
  reserved: number
  available: number
  offerable: number
  committedIncoming: number
  physicalDeficit: number
  plannableDeficit: number
}

export interface DashboardSummary {
  centerCount: number
  resourceCount: number
  transfersByStatus: Partial<Record<TransferStatus, number>>
  needs: { total: number; withPlannableDeficit: number; belowMinimumReserve: number }
  resourceTotals: ResourceTotals[]
}
