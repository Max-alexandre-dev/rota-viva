import { ref } from 'vue'
import { errorMessage } from '../api/apiError'

export function useRequest() {
  const loading = ref(false)
  const error = ref('')

  async function run<T>(action: () => Promise<T>): Promise<T | undefined> {
    loading.value = true
    error.value = ''
    try {
      return await action()
    } catch (e) {
      error.value = errorMessage(e)
      return undefined
    } finally {
      loading.value = false
    }
  }

  return { loading, error, run }
}
