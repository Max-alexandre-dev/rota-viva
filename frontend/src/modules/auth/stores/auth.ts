import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { tokenStorage } from '@/shared/api/tokenStorage'
import type { Coordinator } from '@/modules/coordinators/types'
import { coordinatorService } from '@/modules/coordinators/services/coordinatorService'
import { authService } from '../services/authService'
import type { AuthResponse, LoginPayload, RegisterPayload } from '../types'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(tokenStorage.get())
  const coordinator = ref<Coordinator | null>(null)
  const isAuthenticated = computed(() => Boolean(token.value))

  function startSession(response: AuthResponse) {
    tokenStorage.set(response.accessToken, response.expiresAt)
    token.value = response.accessToken
    coordinator.value = response.coordinator
  }

  async function login(payload: LoginPayload) {
    startSession(await authService.login(payload))
  }

  async function register(payload: RegisterPayload) {
    startSession(await authService.register(payload))
  }

  async function loadCurrent() {
    if (!token.value || coordinator.value) return
    try {
      coordinator.value = await coordinatorService.me()
    } catch {
    }
  }

  function logout() {
    tokenStorage.clear()
    token.value = null
    coordinator.value = null
  }

  return { token, coordinator, isAuthenticated, login, register, loadCurrent, logout }
})
