import { defineStore } from 'pinia'
import { ref } from 'vue'
import { centerService } from '../services/centerService'
import type { Center } from '../types'

export const useCentersStore = defineStore('centers', () => {
  const items = ref<Center[]>([])

  async function fetch() {
    items.value = await centerService.list()
  }

  const nameOf = (id: string) => items.value.find(center => center.id === id)?.name ?? 'Centro desconhecido'

  return { items, fetch, nameOf }
})
