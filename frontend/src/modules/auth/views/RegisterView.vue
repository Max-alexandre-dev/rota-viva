<script setup lang="ts">
import { reactive } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { Route } from 'lucide-vue-next'
import ErrorAlert from '@/shared/components/ErrorAlert.vue'
import PasswordInput from '@/shared/components/PasswordInput.vue'
import { useRequest } from '@/shared/composables/useRequest'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const { loading, error, run } = useRequest()
const form = reactive({ name: '', email: '', password: '' })

async function submit() {
  await run(() => auth.register({ name: form.name.trim(), email: form.email.trim(), password: form.password }))
  if (!error.value) router.replace('/')
}
</script>

<template>
  <div class="auth-page">
    <form class="auth-card card" @submit.prevent="submit">
      <div class="brand auth-brand"><div class="brand-mark"><Route :size="25" :stroke-width="2.7" /></div><div><strong>Rota Viva</strong><small>Logística humanitária</small></div></div>
      <h1>Criar conta de coordenador</h1>
      <ErrorAlert :message="error" />
      <label>Nome<input v-model="form.name" autocomplete="name" required maxlength="120" /></label>
      <label>E-mail<input v-model="form.email" type="email" autocomplete="email" required maxlength="254" /></label>
      <label>Senha (8 a 72 caracteres)<PasswordInput v-model="form.password" autocomplete="new-password" required minlength="8" maxlength="72" /></label>
      <button class="button-primary" type="submit" :disabled="loading">{{ loading ? 'Criando…' : 'Criar conta' }}</button>
      <p class="auth-switch">Já tem conta? <RouterLink :to="{ name: 'login' }">Entrar</RouterLink></p>
    </form>
  </div>
</template>
