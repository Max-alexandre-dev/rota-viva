import { httpClient } from '@/shared/api/httpClient'
import type { AuthResponse, LoginPayload, RegisterPayload } from '../types'

export const authService = {
  login: (payload: LoginPayload) => httpClient.post<AuthResponse>('/coordinators/login', payload),
  register: (payload: RegisterPayload) => httpClient.post<AuthResponse>('/coordinators', payload),
}
