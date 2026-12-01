<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import ErrorAlert from '@/shared/components/ErrorAlert.vue'
import PageHeader from '@/shared/components/PageHeader.vue'
import { useRequest } from '@/shared/composables/useRequest'
import { useCentersStore } from '@/modules/centers/stores/centers'
import { useResourcesStore } from '@/modules/resources/stores/resources'
import { needService } from '../services/needService'
import { NEED_PRIORITIES, priorityLabels, type Need, type NeedPriority } from '../types'

const centers = useCentersStore()
const resources = useResourcesStore()
const needs = ref<Need[]>([])
const list = useRequest()
const save = useRequest()
const filters = reactive({ centerId: '', resourceId: '', priority: '' as NeedPriority | '' })
const editingId = ref<string | null>(null)
const form = reactive({ centerId: '', resourceId: '', target: 0, minimumReserve: 0, priority: 'MEDIA' as NeedPriority })

const rows = computed(() => needs.value.filter(need => !filters.priority || need.priority === filters.priority))

async function load() {
  await list.run(async () => {
    const [result] = await Promise.all([
      needService.list({ centerId: filters.centerId, resourceId: filters.resourceId }),
      centers.fetch(),
      resources.fetch(),
    ])
    needs.value = result
  })
}

function edit(need: Need) {
  editingId.value = need.id
  Object.assign(form, { centerId: need.centerId, resourceId: need.resourceId, target: need.target, minimumReserve: need.minimumReserve, priority: need.priority })
}

function reset() {
  editingId.value = null
  Object.assign(form, { centerId: '', resourceId: '', target: 0, minimumReserve: 0, priority: 'MEDIA' })
}

async function submit() {
  const values = { target: Number(form.target), minimumReserve: Number(form.minimumReserve), priority: form.priority }
  const id = editingId.value
  const saved = await save.run(() => id
    ? needService.update(id, values)
    : needService.create({ ...values, centerId: form.centerId, resourceId: form.resourceId }))
  if (saved) { reset(); await load() }
}

onMounted(load)
</script>

<template>
  <PageHeader eyebrow="ACOMPANHAMENTO DA REDE" title="Necessidades" description="Metas e reservas mínimas por centro. Os déficits são calculados pelo back-end a partir dos saldos." :loading="list.loading.value" @refresh="load" />
  <section class="card card-section">
    <header class="section-header"><div><h3>Necessidades dos centros</h3><p>{{ rows.length }} registro(s)</p></div></header>
    <div class="filters">
      <label>Centro<select v-model="filters.centerId" @change="load"><option value="">Todos</option><option v-for="c in centers.items" :key="c.id" :value="c.id">{{ c.name }}</option></select></label>
      <label>Recurso<select v-model="filters.resourceId" @change="load"><option value="">Todos</option><option v-for="r in resources.items" :key="r.id" :value="r.id">{{ r.name }}</option></select></label>
      <label>Prioridade<select v-model="filters.priority"><option value="">Todas</option><option v-for="p in NEED_PRIORITIES" :key="p" :value="p">{{ priorityLabels[p] }}</option></select></label>
    </div>
    <ErrorAlert :message="list.error.value" />
    <div class="table-wrap">
      <table>
        <thead><tr><th>Centro</th><th>Recurso</th><th>Prioridade</th><th class="num">Meta</th><th class="num">Físico</th><th class="num">Reserva mín.</th><th class="num">Ofertável</th><th class="num">Déficit físico</th><th class="num">Déficit planejável</th><th></th></tr></thead>
        <tbody>
          <tr v-for="need in rows" :key="need.id">
            <td><strong>{{ centers.nameOf(need.centerId) }}</strong></td>
            <td>{{ resources.nameOf(need.resourceId) }}</td>
            <td><span class="priority" :class="need.priority.toLowerCase()">{{ priorityLabels[need.priority] }}</span></td>
            <td class="num">{{ need.target }}</td>
            <td class="num">{{ need.indicators.onHand }}<small v-if="need.indicators.belowMinimumReserve" class="field-error"> abaixo da reserva</small></td>
            <td class="num">{{ need.minimumReserve }}</td>
            <td class="num">{{ need.indicators.offerable }}</td>
            <td class="num">{{ need.indicators.physicalDeficit }}</td>
            <td class="num"><strong>{{ need.indicators.plannableDeficit }}</strong></td>
            <td class="num"><button class="link-button" type="button" @click="edit(need)">Editar</button></td>
          </tr>
          <tr v-if="!list.loading.value && !rows.length"><td colspan="10">{{ list.error.value ? 'Consulta indisponível.' : 'Nenhuma necessidade encontrada.' }}</td></tr>
        </tbody>
      </table>
    </div>
  </section>
  <section class="card card-section spaced">
    <header class="section-header"><div><h3>{{ editingId ? 'Editar necessidade' : 'Registrar necessidade' }}</h3><p>Cada centro tem no máximo uma necessidade por recurso.</p></div></header>
    <ErrorAlert :message="save.error.value" />
    <form class="transfer-form" @submit.prevent="submit">
      <label>Centro<select v-model="form.centerId" required :disabled="!!editingId"><option value="" disabled>Selecione</option><option v-for="c in centers.items" :key="c.id" :value="c.id">{{ c.name }}</option></select></label>
      <label>Recurso<select v-model="form.resourceId" required :disabled="!!editingId"><option value="" disabled>Selecione</option><option v-for="r in resources.items" :key="r.id" :value="r.id">{{ r.name }}</option></select></label>
      <label>Meta<input v-model.number="form.target" type="number" min="0" required /></label>
      <label>Reserva mínima<input v-model.number="form.minimumReserve" type="number" min="0" required /></label>
      <label>Prioridade<select v-model="form.priority"><option v-for="p in NEED_PRIORITIES" :key="p" :value="p">{{ priorityLabels[p] }}</option></select></label>
      <div class="form-actions">
        <button class="button-primary" type="submit" :disabled="save.loading.value">{{ save.loading.value ? 'Salvando…' : editingId ? 'Salvar alterações' : 'Registrar necessidade' }}</button>
        <button v-if="editingId" class="button-secondary" type="button" @click="reset">Cancelar edição</button>
      </div>
    </form>
  </section>
</template>
