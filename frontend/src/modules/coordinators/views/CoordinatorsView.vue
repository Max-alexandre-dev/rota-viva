<script setup lang="ts">
import { onMounted, ref } from 'vue'
import ErrorAlert from '@/shared/components/ErrorAlert.vue'
import PageHeader from '@/shared/components/PageHeader.vue'
import { useRequest } from '@/shared/composables/useRequest'
import { formatDateTime } from '@/shared/utils/format'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { coordinatorService } from '../services/coordinatorService'
import type { Coordinator } from '../types'

const auth = useAuthStore()
const coordinators = ref<Coordinator[]>([])
const { loading, error, run } = useRequest()

async function load() {
  const result = await run(coordinatorService.list)
  if (result) coordinators.value = result
}

onMounted(load)
</script>

<template>
  <PageHeader eyebrow="EQUIPE" title="Coordenadores" description="Pessoas que aprovam e registram operações. Novos coordenadores se cadastram pela tela de criação de conta." :loading="loading" @refresh="load" />
  <section class="card card-section">
    <header class="section-header"><div><h3>Coordenadores cadastrados</h3><p>{{ coordinators.length }} registro(s)</p></div></header>
    <ErrorAlert :message="error" />
    <div class="table-wrap">
      <table>
        <thead><tr><th>Nome</th><th>E-mail</th><th>Cadastro</th></tr></thead>
        <tbody>
          <tr v-for="coordinator in coordinators" :key="coordinator.id">
            <td><strong>{{ coordinator.name }}</strong> <span v-if="coordinator.id === auth.coordinator?.id" class="neutral-badge">você</span></td>
            <td>{{ coordinator.email }}</td><td>{{ formatDateTime(coordinator.createdAt) }}</td>
          </tr>
          <tr v-if="!loading && !coordinators.length"><td colspan="3">{{ error ? 'Consulta indisponível.' : 'Nenhum coordenador encontrado.' }}</td></tr>
        </tbody>
      </table>
    </div>
  </section>
</template>
