<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import ErrorAlert from '@/shared/components/ErrorAlert.vue'
import PageHeader from '@/shared/components/PageHeader.vue'
import { useRequest } from '@/shared/composables/useRequest'
import { formatDateTime } from '@/shared/utils/format'
import { useCentersStore } from '@/modules/centers/stores/centers'
import { useResourcesStore } from '@/modules/resources/stores/resources'
import { inventoryService } from '../services/inventoryService'
import { movementTypeLabels, type MovementType, type StockBalance, type StockMovement } from '../types'

const PAGE_SIZE = 20

const centers = useCentersStore()
const resources = useResourcesStore()
const balances = ref<StockBalance[]>([])
const movements = ref<StockMovement[]>([])
const page = ref(0)
const totalPages = ref(0)
const list = useRequest()
const save = useRequest()
const filters = reactive({ centerId: '', resourceId: '' })
const form = reactive({ centerId: '', resourceId: '', type: 'ENTRADA' as MovementType, quantity: 1, reason: '' })

async function load() {
  await list.run(async () => {
    const [balanceList, movementPage] = await Promise.all([
      inventoryService.balances(filters),
      inventoryService.movements({ ...filters, page: page.value, size: PAGE_SIZE }),
      centers.fetch(),
      resources.fetch(),
    ])
    balances.value = balanceList
    movements.value = movementPage.content
    totalPages.value = movementPage.totalPages
  })
}

function applyFilters() {
  page.value = 0
  load()
}

function goToPage(target: number) {
  page.value = target
  load()
}

async function submit() {
  const saved = await save.run(() => inventoryService.registerMovement({ ...form, quantity: Number(form.quantity), reason: form.reason.trim() }))
  if (saved) {
    Object.assign(form, { quantity: 1, reason: '' })
    page.value = 0
    await load()
  }
}

onMounted(load)
</script>

<template>
  <PageHeader eyebrow="OPERAÇÕES DE ESTOQUE" title="Estoques" description="Saldos físicos, reservados e disponíveis por centro, com o histórico de movimentações." :loading="list.loading.value" @refresh="load" />
  <ErrorAlert :message="list.error.value" />
  <section class="card card-section">
    <header class="section-header"><div><h3>Saldos por centro e recurso</h3><p>{{ balances.length }} saldo(s)</p></div></header>
    <div class="filters">
      <label>Centro<select v-model="filters.centerId" @change="applyFilters"><option value="">Todos</option><option v-for="c in centers.items" :key="c.id" :value="c.id">{{ c.name }}</option></select></label>
      <label>Recurso<select v-model="filters.resourceId" @change="applyFilters"><option value="">Todos</option><option v-for="r in resources.items" :key="r.id" :value="r.id">{{ r.name }}</option></select></label>
    </div>
    <div class="table-wrap">
      <table>
        <thead><tr><th>Centro</th><th>Recurso</th><th class="num">Físico</th><th class="num">Reservado</th><th class="num">Disponível</th></tr></thead>
        <tbody>
          <tr v-for="b in balances" :key="b.centerId + b.resourceId">
            <td><strong>{{ centers.nameOf(b.centerId) }}</strong></td><td>{{ resources.nameOf(b.resourceId) }}</td>
            <td class="num">{{ b.onHand }} {{ resources.unitOf(b.resourceId) }}</td><td class="num">{{ b.reserved }}</td><td class="num"><strong>{{ b.available }}</strong></td>
          </tr>
          <tr v-if="!list.loading.value && !balances.length"><td colspan="5">{{ list.error.value ? 'Consulta indisponível.' : 'Nenhum saldo encontrado.' }}</td></tr>
        </tbody>
      </table>
    </div>
  </section>
  <div class="transfers-layout spaced">
    <section class="card card-section">
      <header class="section-header"><div><h3>Registrar movimentação</h3><p>Entrada soma ao físico; ajuste corrige a contagem (positivo ou negativo).</p></div></header>
      <ErrorAlert :message="save.error.value" />
      <form class="transfer-form" @submit.prevent="submit">
        <label>Centro<select v-model="form.centerId" required><option value="" disabled>Selecione</option><option v-for="c in centers.items" :key="c.id" :value="c.id">{{ c.name }}</option></select></label>
        <label>Recurso<select v-model="form.resourceId" required><option value="" disabled>Selecione</option><option v-for="r in resources.items" :key="r.id" :value="r.id">{{ r.name }}</option></select></label>
        <label>Tipo<select v-model="form.type"><option v-for="(label, type) in movementTypeLabels" :key="type" :value="type">{{ label }}</option></select></label>
        <label>Quantidade<input v-model.number="form.quantity" type="number" required /></label>
        <label class="form-wide">Justificativa<textarea v-model="form.reason" rows="3" required maxlength="500" /></label>
        <button class="button-primary form-wide" type="submit" :disabled="save.loading.value">{{ save.loading.value ? 'Registrando…' : 'Registrar movimentação' }}</button>
      </form>
    </section>
    <section class="card card-section">
      <header class="section-header"><div><h3>Movimentações</h3><p>Mais recentes primeiro</p></div></header>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Data</th><th>Tipo</th><th>Centro</th><th>Recurso</th><th class="num">Quantidade</th><th>Justificativa</th></tr></thead>
          <tbody>
            <tr v-for="m in movements" :key="m.id">
              <td>{{ formatDateTime(m.createdAt) }}</td><td>{{ m.type }}</td><td>{{ centers.nameOf(m.centerId) }}</td><td>{{ resources.nameOf(m.resourceId) }}</td>
              <td class="num"><strong>{{ m.quantityDelta > 0 ? '+' : '' }}{{ m.quantityDelta }}</strong></td><td>{{ m.reason }}</td>
            </tr>
            <tr v-if="!list.loading.value && !movements.length"><td colspan="6">Nenhuma movimentação encontrada.</td></tr>
          </tbody>
        </table>
      </div>
      <div v-if="totalPages > 1" class="pagination">
        <button class="button-secondary" type="button" :disabled="page === 0 || list.loading.value" @click="goToPage(page - 1)">Anterior</button>
        <span>Página {{ page + 1 }} de {{ totalPages }}</span>
        <button class="button-secondary" type="button" :disabled="page + 1 >= totalPages || list.loading.value" @click="goToPage(page + 1)">Próxima</button>
      </div>
    </section>
  </div>
</template>
