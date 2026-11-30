import { defineStore } from 'pinia'
import { ref } from 'vue'
import { healthService } from '../services/health'

// Compartilha somente o diagnóstico de conexão, nunca dados de cadastros.
export const useConnectionStore = defineStore('connection', () => {
  const loading = ref(false)
  const checked = ref(false)
  const error = ref<string | null>(null)

  async function check() {
    if (loading.value) return
    loading.value = true
    error.value = null
    checked.value = false
    try {
      await healthService.check()
      checked.value = true
    } catch (cause) {
      error.value = cause instanceof Error ? cause.message : 'Não foi possível verificar a conexão.'
    } finally {
      loading.value = false
    }
  }

  return { loading, checked, error, check }
})
