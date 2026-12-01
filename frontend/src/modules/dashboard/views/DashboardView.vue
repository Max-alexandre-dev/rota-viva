<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowLeftRight, ArrowUpRight, Boxes, Building2, CircleAlert } from 'lucide-vue-next'
import ErrorAlert from '@/shared/components/ErrorAlert.vue'
import PageHeader from '@/shared/components/PageHeader.vue'
import { useRequest } from '@/shared/composables/useRequest'
import { formatNumber } from '@/shared/utils/format'
import { useResourcesStore } from '@/modules/resources/stores/resources'
import { TRANSFER_STATUSES, statusLabels } from '@/modules/transfers/types'
import { dashboardService } from '../services/dashboardService'
import type { DashboardSummary } from '../types'

const resources = useResourcesStore()
const summary = ref<DashboardSummary | null>(null)
const { loading, error, run } = useRequest()

const totalOnHand = computed(() => summary.value?.resourceTotals.reduce((sum, r) => sum + r.onHand, 0) ?? 0)

async function load() {
  await run(async () => {
    const [result] = await Promise.all([dashboardService.summary(), resources.fetch()])
    summary.value = result
  })
}

onMounted(load)
</script>

<template>
  <PageHeader eyebrow="CENTRAL DE OPERAÇÕES" title="Coordene recursos onde eles fazem falta." description="Resumo consolidado da rede de centros, calculado pelo back-end." :loading="loading" @refresh="load" />
  <ErrorAlert :message="error" />
  <template v-if="summary">
    <div class="kpi-grid">
      <div class="card kpi"><span class="kpi-icon"><Building2 :size="20" /></span><div><span class="kpi-label">Centros</span><strong>{{ summary.centerCount }}</strong><small>{{ summary.resourceCount }} recurso(s) cadastrados</small></div></div>
      <div class="card kpi"><span class="kpi-icon blue"><Boxes :size="20" /></span><div><span class="kpi-label">Unidades em estoque</span><strong>{{ formatNumber(totalOnHand) }}</strong><small>Todos os recursos</small></div></div>
      <div class="card kpi"><span class="kpi-icon amber"><CircleAlert :size="20" /></span><div><span class="kpi-label">Necessidades com déficit</span><strong>{{ summary.needs.withPlannableDeficit }}</strong><small>{{ summary.needs.belowMinimumReserve }} abaixo da reserva mínima</small></div></div>
      <div class="card kpi"><span class="kpi-icon"><ArrowLeftRight :size="20" /></span><div><span class="kpi-label">Propostas pendentes</span><strong>{{ summary.transfersByStatus.PROPOSTA ?? 0 }}</strong><small>Aguardando decisão</small></div></div>
    </div>
    <div class="dashboard-grid">
      <section class="card card-section">
        <header class="section-header"><div><h3>Totais por recurso</h3><p>Somatório de todos os centros</p></div><RouterLink to="/estoques" class="link">Estoques <ArrowUpRight :size="15" /></RouterLink></header>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Recurso</th><th class="num">Físico</th><th class="num">Reservado</th><th class="num">Ofertável</th><th class="num">Déficit planejável</th></tr></thead>
            <tbody>
              <tr v-for="r in summary.resourceTotals" :key="r.resourceId">
                <td><strong>{{ resources.nameOf(r.resourceId) }}</strong></td><td class="num">{{ formatNumber(r.onHand) }}</td><td class="num">{{ formatNumber(r.reserved) }}</td>
                <td class="num">{{ formatNumber(r.offerable) }}</td><td class="num"><strong>{{ formatNumber(r.plannableDeficit) }}</strong></td>
              </tr>
              <tr v-if="!summary.resourceTotals.length"><td colspan="5">Nenhum saldo registrado.</td></tr>
            </tbody>
          </table>
        </div>
      </section>
      <section class="card card-section">
        <header class="section-header"><div><h3>Transferências por status</h3><p>{{ summary.needs.total }} necessidade(s) cadastradas</p></div><RouterLink to="/transferencias" class="link">Transferências <ArrowUpRight :size="15" /></RouterLink></header>
        <div v-for="status in TRANSFER_STATUSES" :key="status" class="status-row">
          <span class="status-pill" :class="`status-${status.toLowerCase()}`">{{ statusLabels[status] }}</span>
          <strong>{{ summary.transfersByStatus[status] ?? 0 }}</strong>
        </div>
      </section>
    </div>
  </template>
</template>
