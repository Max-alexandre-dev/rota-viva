import type { Coordinator } from '@/modules/coordinators/types'

export interface AuthResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
  expiresAt: string
  coordinator: Coordinator
}

export interface LoginPayload {
  email: string
  password: string
}

export interface RegisterPayload {
  name: string
  email: string
  password: string
}
