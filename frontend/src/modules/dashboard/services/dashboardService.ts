import { httpClient } from '@/shared/api/httpClient'
import type { DashboardSummary } from '../types'

export const dashboardService = {
  summary: () => httpClient.get<DashboardSummary>('/dashboard/summary'),
}
