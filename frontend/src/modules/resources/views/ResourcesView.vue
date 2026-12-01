<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import ErrorAlert from '@/shared/components/ErrorAlert.vue'
import PageHeader from '@/shared/components/PageHeader.vue'
import { useRequest } from '@/shared/composables/useRequest'
import { resourceService } from '../services/resourceService'
import { useResourcesStore } from '../stores/resources'
import type { Resource } from '../types'

const resources = useResourcesStore()
const list = useRequest()
const save = useRequest()
const editingId = ref<string | null>(null)
const form = reactive({ name: '', unit: '', estimatedUnitWeightKg: 1 })

const load = () => list.run(resources.fetch)

function edit(resource: Resource) {
  editingId.value = resource.id
  Object.assign(form, { name: resource.name, unit: resource.unit, estimatedUnitWeightKg: resource.estimatedUnitWeightKg })
}

function reset() {
  editingId.value = null
  Object.assign(form, { name: '', unit: '', estimatedUnitWeightKg: 1 })
}

async function submit() {
  const payload = { name: form.name.trim(), unit: form.unit.trim(), estimatedUnitWeightKg: Number(form.estimatedUnitWeightKg) }
  const id = editingId.value
  const saved = await save.run(() => (id ? resourceService.update(id, payload) : resourceService.create(payload)))
  if (saved) { reset(); await load() }
}

onMounted(load)
</script>

<template>
  <PageHeader eyebrow="CADASTROS" title="Recursos" description="Tipos de recursos distribuídos entre os centros." :loading="list.loading.value" @refresh="load" />
  <div class="transfers-layout">
    <section class="card card-section">
      <header class="section-header"><div><h3>{{ editingId ? 'Editar recurso' : 'Novo recurso' }}</h3><p>O peso estimado ajuda a planejar o transporte.</p></div></header>
      <ErrorAlert :message="save.error.value" />
      <form class="transfer-form" @submit.prevent="submit">
        <label class="form-wide">Nome<input v-model="form.name" required maxlength="120" placeholder="Água mineral 1,5 L" /></label>
        <label>Unidade<input v-model="form.unit" required maxlength="30" placeholder="garrafa" /></label>
        <label>Peso unitário (kg)<input v-model.number="form.estimatedUnitWeightKg" type="number" min="0.001" step="0.001" required /></label>
        <button class="button-primary" type="submit" :disabled="save.loading.value">{{ save.loading.value ? 'Salvando…' : editingId ? 'Salvar alterações' : 'Cadastrar recurso' }}</button>
        <button v-if="editingId" class="button-secondary" type="button" @click="reset">Cancelar edição</button>
      </form>
    </section>
    <section class="card card-section">
      <header class="section-header"><div><h3>Recursos cadastrados</h3><p>{{ resources.items.length }} registro(s)</p></div></header>
      <ErrorAlert :message="list.error.value" />
      <div class="table-wrap">
        <table>
          <thead><tr><th>Nome</th><th>Unidade</th><th class="num">Peso (kg)</th><th></th></tr></thead>
          <tbody>
            <tr v-for="resource in resources.items" :key="resource.id">
              <td><strong>{{ resource.name }}</strong></td><td>{{ resource.unit }}</td><td class="num">{{ resource.estimatedUnitWeightKg }}</td>
              <td class="num"><button class="link-button" type="button" @click="edit(resource)">Editar</button></td>
            </tr>
            <tr v-if="!list.loading.value && !resources.items.length"><td colspan="4">{{ list.error.value ? 'Consulta indisponível.' : 'Nenhum recurso cadastrado.' }}</td></tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
