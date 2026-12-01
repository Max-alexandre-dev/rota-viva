<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ArrowLeftRight } from 'lucide-vue-next'
import ErrorAlert from '@/shared/components/ErrorAlert.vue'
import PageHeader from '@/shared/components/PageHeader.vue'
import { useRequest } from '@/shared/composables/useRequest'
import { formatDateTime } from '@/shared/utils/format'
import { useCentersStore } from '@/modules/centers/stores/centers'
import { useResourcesStore } from '@/modules/resources/stores/resources'
import { priorityLabels } from '@/modules/needs/types'
import { transferService } from '../services/transferService'
import { TRANSFER_STATUSES, statusLabels, type Transfer, type TransferEvent, type TransferStatus, type TransferSuggestion } from '../types'

const centers = useCentersStore()
const resources = useResourcesStore()
const transfers = ref<Transfer[]>([])
const suggestions = ref<TransferSuggestion[]>([])
const events = ref<Record<string, TransferEvent[]>>({})
const list = useRequest()
const save = useRequest()
const decision = useRequest()
const suggest = useRequest()
const filters = reactive({ status: '' as TransferStatus | '', centerId: '', resourceId: '' })
const form = reactive({ originCenterId: '', destinationCenterId: '', resourceId: '', quantity: 1, reason: '' })
const suggestionResourceId = ref('')

async function load() {
  await list.run(async () => {
    const [result] = await Promise.all([transferService.list(filters), centers.fetch(), resources.fetch()])
    transfers.value = result
  })
}

async function loadSuggestions() {
  const result = await suggest.run(() => transferService.suggestions(suggestionResourceId.value))
  if (result) suggestions.value = result
}

function useSuggestion(suggestion: TransferSuggestion) {
  Object.assign(form, {
    originCenterId: suggestion.originCenterId,
    destinationCenterId: suggestion.destinationCenterId,
    resourceId: suggestion.resourceId,
    quantity: suggestion.quantity,
    reason: suggestion.reason,
  })
}

async function submit() {
  const saved = await save.run(() => transferService.create({ ...form, quantity: Number(form.quantity), reason: form.reason.trim() }))
  if (saved) {
    Object.assign(form, { quantity: 1, reason: '' })
    suggestions.value = []
    await load()
  }
}

async function approve(transfer: Transfer) {
  if (await decision.run(() => transferService.approve(transfer.id))) await load()
}

async function reject(transfer: Transfer) {
  const reason = window.prompt('Motivo da rejeição:')
  if (reason === null) return
  if (await decision.run(() => transferService.reject(transfer.id, reason.trim()))) await load()
}

async function cancel(transfer: Transfer) {
  const reason = window.prompt('Motivo do cancelamento:')
  if (reason === null) return
  if (await decision.run(() => transferService.cancel(transfer.id, reason.trim()))) await load()
}

async function toggleEvents(transfer: Transfer) {
  if (events.value[transfer.id]) {
    delete events.value[transfer.id]
    return
  }
  const result = await decision.run(() => transferService.events(transfer.id))
  if (result) events.value[transfer.id] = result
}

onMounted(load)
</script>

<template>
  <PageHeader eyebrow="OPERAÇÕES DE ESTOQUE" title="Transferências" description="Propostas entre centros. A aprovação reserva o saldo na origem; nada é entregue sem confirmação humana." :loading="list.loading.value" @refresh="load" />
  <div class="transfers-layout">
    <div class="stack">
      <section class="card card-section">
        <header class="section-header"><div><h3>Sugestões automáticas</h3><p>Calculadas pelo back-end a partir dos ofertáveis e déficits.</p></div></header>
        <ErrorAlert :message="suggest.error.value" />
        <div class="filters">
          <label>Recurso<select v-model="suggestionResourceId"><option value="">Todos</option><option v-for="r in resources.items" :key="r.id" :value="r.id">{{ r.name }}</option></select></label>
          <button class="button-secondary" type="button" :disabled="suggest.loading.value" @click="loadSuggestions">{{ suggest.loading.value ? 'Calculando…' : 'Gerar sugestões' }}</button>
        </div>
        <div v-for="(s, index) in suggestions" :key="index" class="suggestion">
          <span class="transfer-icon"><ArrowLeftRight :size="19" /></span>
          <div class="suggestion-main">
            <strong>{{ centers.nameOf(s.originCenterId) }} → {{ centers.nameOf(s.destinationCenterId) }}</strong>
            <small>{{ s.quantity }} {{ resources.unitOf(s.resourceId) }} de {{ resources.nameOf(s.resourceId) }} · prioridade {{ priorityLabels[s.destinationPriority] }}</small>
            <p>{{ s.reason }}</p>
          </div>
          <button class="link-button" type="button" @click="useSuggestion(s)">Usar</button>
        </div>
      </section>
      <section class="card card-section">
        <header class="section-header"><div><h3>Nova proposta</h3><p>A disponibilidade é validada pelo back-end.</p></div></header>
        <ErrorAlert :message="save.error.value" />
        <form class="transfer-form" @submit.prevent="submit">
          <label>Origem<select v-model="form.originCenterId" required><option value="" disabled>Selecione</option><option v-for="c in centers.items" :key="c.id" :value="c.id">{{ c.name }}</option></select></label>
          <label>Destino<select v-model="form.destinationCenterId" required><option value="" disabled>Selecione</option><option v-for="c in centers.items" :key="c.id" :value="c.id">{{ c.name }}</option></select></label>
          <label>Recurso<select v-model="form.resourceId" required><option value="" disabled>Selecione</option><option v-for="r in resources.items" :key="r.id" :value="r.id">{{ r.name }} ({{ r.unit }})</option></select></label>
          <label>Quantidade<input v-model.number="form.quantity" type="number" min="1" required /></label>
          <label class="form-wide">Justificativa<textarea v-model="form.reason" rows="3" required maxlength="500" /></label>
          <button class="button-primary form-wide" type="submit" :disabled="save.loading.value">{{ save.loading.value ? 'Salvando…' : 'Criar proposta' }}</button>
        </form>
      </section>
    </div>
    <section class="card card-section">
      <header class="section-header"><div><h3>Transferências</h3><p>{{ transfers.length }} registro(s)</p></div></header>
      <div class="filters">
        <label>Status<select v-model="filters.status" @change="load"><option value="">Todos</option><option v-for="s in TRANSFER_STATUSES" :key="s" :value="s">{{ statusLabels[s] }}</option></select></label>
        <label>Centro<select v-model="filters.centerId" @change="load"><option value="">Todos</option><option v-for="c in centers.items" :key="c.id" :value="c.id">{{ c.name }}</option></select></label>
        <label>Recurso<select v-model="filters.resourceId" @change="load"><option value="">Todos</option><option v-for="r in resources.items" :key="r.id" :value="r.id">{{ r.name }}</option></select></label>
      </div>
      <ErrorAlert :message="list.error.value || decision.error.value" />
      <div class="transfer-list">
        <article v-for="t in transfers" :key="t.id" class="transfer-item">
          <div class="transfer-item-top"><span class="status-pill" :class="`status-${t.status.toLowerCase()}`">{{ statusLabels[t.status] }}</span><small>{{ formatDateTime(t.createdAt) }}</small></div>
          <p class="route-line">{{ centers.nameOf(t.originCenterId) }} → {{ centers.nameOf(t.destinationCenterId) }}</p>
          <p>{{ t.quantity }} {{ resources.unitOf(t.resourceId) }} de {{ resources.nameOf(t.resourceId) }} · {{ t.reason }}</p>
          <ul v-if="events[t.id]" class="event-list">
            <li v-for="e in events[t.id]" :key="e.id">{{ formatDateTime(e.createdAt) }} · {{ e.type }}</li>
          </ul>
          <div class="transfer-actions">
            <button class="link-button" type="button" @click="toggleEvents(t)">{{ events[t.id] ? 'Ocultar histórico' : 'Histórico' }}</button>
            <template v-if="t.status === 'PROPOSTA'">
              <button class="approve-button" type="button" :disabled="decision.loading.value" @click="approve(t)">Aprovar</button>
              <button class="reject-button" type="button" :disabled="decision.loading.value" @click="reject(t)">Rejeitar</button>
            </template>
            <button v-if="t.status === 'APROVADA'" class="reject-button" type="button" :disabled="decision.loading.value" @click="cancel(t)">Cancelar</button>
          </div>
        </article>
        <p v-if="!list.loading.value && !transfers.length" class="list-state">{{ list.error.value ? 'Consulta indisponível.' : 'Nenhuma transferência encontrada.' }}</p>
      </div>
    </section>
  </div>
</template>
