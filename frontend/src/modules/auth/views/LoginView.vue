<script setup lang="ts">
import { reactive } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Route } from 'lucide-vue-next'
import ErrorAlert from '@/shared/components/ErrorAlert.vue'
import PasswordInput from '@/shared/components/PasswordInput.vue'
import { useRequest } from '@/shared/composables/useRequest'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const { loading, error, run } = useRequest()
const form = reactive({ email: '', password: '' })

async function submit() {
  await run(() => auth.login({ email: form.email.trim(), password: form.password }))
  if (!error.value) router.replace(typeof route.query.redirect === 'string' ? route.query.redirect : '/')
}
</script>

<template>
  <div class="auth-page">
    <form class="auth-card card" @submit.prevent="submit">
      <div class="brand auth-brand"><div class="brand-mark"><Route :size="25" :stroke-width="2.7" /></div><div><strong>Rota Viva</strong><small>Logística humanitária</small></div></div>
      <h1>Entrar</h1>
      <p v-if="route.query.expired" class="auth-hint">Sua sessão expirou. Entre novamente.</p>
      <ErrorAlert :message="error" />
      <label>E-mail<input v-model="form.email" type="email" autocomplete="username" required maxlength="254" /></label>
      <label>Senha<PasswordInput v-model="form.password" autocomplete="current-password" required maxlength="72" /></label>
      <button class="button-primary" type="submit" :disabled="loading">{{ loading ? 'Entrando…' : 'Entrar' }}</button>
      <p class="auth-switch">Ainda não tem conta? <RouterLink :to="{ name: 'register' }">Cadastre-se</RouterLink></p>
    </form>
  </div>
</template>
