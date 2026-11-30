<script setup lang="ts">
import { onMounted } from 'vue'
import { CircleAlert, Search, RefreshCw, LoaderCircle, LockKeyhole, Inbox } from 'lucide-vue-next'
import { useConnectionStore } from '../stores/connection'
import type { CatalogPresentation } from './catalogs'
import '../catalog.css'

defineProps<{ presentation: CatalogPresentation }>()
const connection = useConnectionStore()
onMounted(() => {
  if (!connection.checked && !connection.error) void connection.check()
})
</script>

<template>
  <div class="catalog-screen">
    <div class="intro">
      <div>
        <p class="eyebrow">CADASTROS DA REDE</p>
        <h2>{{ presentation.title }}</h2>
        <p>{{ presentation.description }}</p>
      </div>
      <span class="tag">Integração pendente</span>
    </div>

    <aside class="catalog-unavailable" aria-labelledby="availability-title">
      <LockKeyhole :size="21" aria-hidden="true" />
      <div>
        <h3 id="availability-title">Consulta e cadastro indisponíveis</h3>
        <p>Este módulo aguarda integração. Ainda não é possível consultar ou salvar registros. Edição e exclusão também estão indisponíveis.</p>
      </div>
    </aside>

    <div class="catalog-layout">
      <section class="card card-section catalog-list" aria-labelledby="catalog-list-title">
        <header class="section-header">
          <div><h3 id="catalog-list-title">{{ presentation.listTitle }}</h3><p>Consulta indisponível</p></div>
          <Inbox :size="21" class="catalog-icon" aria-hidden="true" />
        </header>

        <label class="catalog-search" for="catalog-search">
          <span>{{ presentation.searchLabel }}</span>
          <span class="catalog-search-input"><Search :size="18" aria-hidden="true" /><input id="catalog-search" type="search" disabled placeholder="Busca indisponível" aria-describedby="catalog-search-hint" /></span>
        </label>
        <p id="catalog-search-hint" class="catalog-hint">A busca será liberada junto com a consulta dos registros.</p>

        <div class="table-wrap" tabindex="0" role="region" :aria-label="presentation.listTitle">
          <table>
            <caption class="catalog-sr-only">{{ presentation.listTitle }} — integração pendente</caption>
            <thead><tr><th v-for="column in presentation.columns" :key="column" scope="col">{{ column }}</th></tr></thead>
            <tbody><tr><td :colspan="presentation.columns.length">
              <div class="catalog-empty">
                <span class="catalog-empty-icon"><Inbox :size="28" aria-hidden="true" /></span>
                <strong>Listagem ainda indisponível</strong>
                <p>{{ presentation.emptyDescription }}</p>
                <small>Não há dados carregados para este módulo.</small>
              </div>
            </td></tr></tbody>
          </table>
        </div>
      </section>

      <section class="card card-section catalog-registration" aria-labelledby="catalog-form-title">
        <header class="section-header">
          <div><h3 id="catalog-form-title">{{ presentation.formTitle }}</h3><p>Disponível após a integração</p></div>
          <LockKeyhole :size="20" class="catalog-icon" aria-hidden="true" />
        </header>
        <p id="catalog-form-hint" class="catalog-form-notice">Prévia do cadastro. Os campos aguardam confirmação e o formulário está desabilitado.</p>
        <form @submit.prevent aria-describedby="catalog-form-hint">
          <fieldset disabled class="catalog-fields">
            <legend class="catalog-sr-only">{{ presentation.formTitle }} — indisponível</legend>
            <label v-for="field in presentation.fields" :key="field.key" :for="`catalog-${field.key}`">
              {{ field.label }}
              <input :id="`catalog-${field.key}`" :type="field.type" :placeholder="field.placeholder" :aria-describedby="field.hint ? `hint-${field.key}` : undefined" />
              <small v-if="field.hint" :id="`hint-${field.key}`">{{ field.hint }}</small>
            </label>
            <button type="submit" class="button-primary" disabled><LockKeyhole :size="16" aria-hidden="true" /> Cadastro indisponível</button>
          </fieldset>
        </form>
      </section>
    </div>

    <section class="card card-section catalog-connection" aria-labelledby="connection-title" :aria-busy="connection.loading">
      <div>
        <h3 id="connection-title">Conexão com o sistema</h3>
        <div role="status" aria-live="polite">
          <p v-if="connection.loading"><LoaderCircle :size="16" class="spin" aria-hidden="true" /> Verificando conexão…</p>
          <p v-else-if="connection.checked" class="catalog-connected">Conexão verificada. Este módulo continua aguardando integração.</p>
          <p v-else-if="!connection.error">Verifique se o sistema está acessível.</p>
        </div>
        <p v-if="connection.error" role="alert" class="catalog-connection-error"><CircleAlert :size="18" aria-hidden="true" />{{ connection.error }}</p>
      </div>
      <button type="button" class="catalog-check-button" :disabled="connection.loading" @click="connection.check()"><RefreshCw :size="16" aria-hidden="true" />{{ connection.loading ? 'Verificando…' : 'Verificar conexão' }}</button>
    </section>
  </div>
</template>
