import { defineStore } from 'pinia'
import { ref } from 'vue'
import { resourceService } from '../services/resourceService'
import type { Resource } from '../types'

export const useResourcesStore = defineStore('resources', () => {
  const items = ref<Resource[]>([])

  async function fetch() {
    items.value = await resourceService.list()
  }

  const find = (id: string) => items.value.find(resource => resource.id === id)
  const nameOf = (id: string) => find(id)?.name ?? 'Recurso desconhecido'
  const unitOf = (id: string) => find(id)?.unit ?? ''

  return { items, fetch, nameOf, unitOf }
})
