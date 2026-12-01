<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import ErrorAlert from '@/shared/components/ErrorAlert.vue'
import PageHeader from '@/shared/components/PageHeader.vue'
import { useRequest } from '@/shared/composables/useRequest'
import { formatDateTime } from '@/shared/utils/format'
import { centerService } from '../services/centerService'
import { useCentersStore } from '../stores/centers'
import type { Center } from '../types'

const centers = useCentersStore()
const list = useRequest()
const save = useRequest()
const editingId = ref<string | null>(null)
const form = reactive({ name: '', region: '' })

const load = () => list.run(centers.fetch)

function edit(center: Center) {
  editingId.value = center.id
  Object.assign(form, { name: center.name, region: center.region })
}

function reset() {
  editingId.value = null
  Object.assign(form, { name: '', region: '' })
}

async function submit() {
  const payload = { name: form.name.trim(), region: form.region.trim() }
  const id = editingId.value
  const saved = await save.run(() => (id ? centerService.update(id, payload) : centerService.create(payload)))
  if (saved) { reset(); await load() }
}

onMounted(load)
</script>

<template>
  <PageHeader eyebrow="CADASTROS" title="Centros de apoio" description="Centros que recebem, guardam e redistribuem recursos." :loading="list.loading.value" @refresh="load" />
  <div class="transfers-layout">
    <section class="card card-section">
      <header class="section-header"><div><h3>{{ editingId ? 'Editar centro' : 'Novo centro' }}</h3><p>Nome e região são obrigatórios.</p></div></header>
      <ErrorAlert :message="save.error.value" />
      <form class="transfer-form" @submit.prevent="submit">
        <label class="form-wide">Nome<input v-model="form.name" required maxlength="120" /></label>
        <label class="form-wide">Região<input v-model="form.region" required maxlength="120" /></label>
        <button class="button-primary" type="submit" :disabled="save.loading.value">{{ save.loading.value ? 'Salvando…' : editingId ? 'Salvar alterações' : 'Cadastrar centro' }}</button>
        <button v-if="editingId" class="button-secondary" type="button" @click="reset">Cancelar edição</button>
      </form>
    </section>
    <section class="card card-section">
      <header class="section-header"><div><h3>Centros cadastrados</h3><p>{{ centers.items.length }} registro(s)</p></div></header>
      <ErrorAlert :message="list.error.value" />
      <div class="table-wrap">
        <table>
          <thead><tr><th>Nome</th><th>Região</th><th>Cadastro</th><th></th></tr></thead>
          <tbody>
            <tr v-for="center in centers.items" :key="center.id">
              <td><strong>{{ center.name }}</strong></td><td>{{ center.region }}</td><td>{{ formatDateTime(center.createdAt) }}</td>
              <td class="num"><button class="link-button" type="button" @click="edit(center)">Editar</button></td>
            </tr>
            <tr v-if="!list.loading.value && !centers.items.length"><td colspan="4">{{ list.error.value ? 'Consulta indisponível.' : 'Nenhum centro cadastrado.' }}</td></tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
