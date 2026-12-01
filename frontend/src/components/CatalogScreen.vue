<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { CircleAlert, RefreshCw, LoaderCircle, Plus } from 'lucide-vue-next'
import { centersService, resourcesService, type Center, type Resource } from '../services/operations'
import type { CatalogPresentation } from './catalogs'
import '../catalog.css'

const props = defineProps<{ presentation: CatalogPresentation }>()
const records = ref<(Center | Resource)[]>([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const query = ref('')
const form = reactive({ name: '', region: '', unit: '', estimatedUnitWeightKg: 0 })
const enabled = computed(() => props.presentation.kind !== 'coordinators')
const filtered = computed(() => records.value.filter(row => JSON.stringify(row).toLocaleLowerCase('pt-BR').includes(query.value.toLocaleLowerCase('pt-BR'))))

async function load() {
  if (!enabled.value) return
  loading.value = true
  error.value = ''
  try { records.value = props.presentation.kind === 'centers' ? await centersService.list() : await resourcesService.list() }
  catch (cause) { error.value = cause instanceof Error ? cause.message : 'Falha ao consultar a API.' }
  finally { loading.value = false }
}
async function create() {
  saving.value = true; error.value = ''
  try {
    if (props.presentation.kind === 'centers') await centersService.create({ name: form.name.trim(), region: form.region.trim() })
    else await resourcesService.create({ name: form.name.trim(), unit: form.unit.trim(), estimatedUnitWeightKg: Number(form.estimatedUnitWeightKg) })
    form.name = ''; form.region = ''; form.unit = ''; form.estimatedUnitWeightKg = 0
    await load()
  } catch (cause) { error.value = cause instanceof Error ? cause.message : 'Falha ao salvar registro.' }
  finally { saving.value = false }
}
onMounted(load)
</script>

<template>
  <div class="catalog-screen">
    <div class="intro"><div><p class="eyebrow">CADASTROS DA REDE</p><h2>{{ presentation.title }}</h2><p>{{ presentation.description }}</p></div><span class="tag">{{ enabled ? 'API de produção' : 'Preservado' }}</span></div>
    <aside v-if="!enabled" class="catalog-unavailable"><CircleAlert :size="21"/><div><h3>Coordenadores preservado</h3><p>O módulo continua disponível na versão existente. O backend exige autenticação para as operações protegidas.</p></div></aside>
    <div v-if="enabled" class="catalog-layout">
      <section class="card card-section catalog-list"><header class="section-header"><div><h3>{{ presentation.listTitle }}</h3><p>{{ loading ? 'Carregando…' : `${records.length} registro(s)` }}</p></div><button class="refresh-button" type="button" aria-label="Atualizar listagem" :disabled="loading" @click="load"><LoaderCircle v-if="loading" :size="17" class="spin"/><RefreshCw v-else :size="17"/></button></header>
        <label class="catalog-search">{{ presentation.searchLabel }}<input v-model="query" type="search" placeholder="Buscar" /></label>
        <p v-if="error" class="api-error" role="alert"><CircleAlert :size="18"/>{{ error }}</p>
        <div class="table-wrap"><table><thead><tr><th v-for="column in presentation.columns" :key="column">{{ column }}</th></tr></thead><tbody><tr v-for="row in filtered" :key="row.id"><td>{{ row.name }}</td><td v-if="presentation.kind === 'centers'">{{ (row as Center).region }}</td><template v-else><td>{{ (row as Resource).unit }}</td><td>{{ (row as Resource).estimatedUnitWeightKg }} kg</td></template></tr><tr v-if="!loading && !filtered.length"><td :colspan="presentation.columns.length">{{ error ? 'A listagem está indisponível.' : 'Nenhum registro encontrado.' }}</td></tr></tbody></table></div>
      </section>
      <section class="card card-section catalog-registration"><header class="section-header"><div><h3>{{ presentation.formTitle }}</h3><p>Dados gravados na API</p></div><Plus :size="20"/></header><form class="catalog-fields" @submit.prevent="create"><label>Nome<input v-model="form.name" required maxlength="120"/></label><label v-if="presentation.kind === 'centers'">Região<input v-model="form.region" required maxlength="120"/></label><template v-else><label>Unidade<input v-model="form.unit" required maxlength="40"/></label><label>Peso estimado por unidade (kg)<input v-model.number="form.estimatedUnitWeightKg" type="number" min="0.001" step="0.001" required/></label></template><button class="button-primary" type="submit" :disabled="saving"><LoaderCircle v-if="saving" :size="16" class="spin"/>{{ saving ? 'Salvando…' : 'Cadastrar' }}</button></form>
      </section>
    </div>
  </div>
</template>
