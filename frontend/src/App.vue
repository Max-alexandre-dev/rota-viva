<script setup lang="ts">
import { computed, ref } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import { LayoutDashboard, Building2, Boxes, ClipboardList, ArrowLeftRight, Menu, X, Route, CircleHelp, Users } from 'lucide-vue-next'
import { authToken } from './services/api'
import { authService } from './services/operations'
const route = useRoute(); const menuOpen = ref(false); const loginOpen = ref(false); const authenticated = ref(Boolean(authToken.get()))
const email = ref(''); const password = ref(''); const authError = ref(''); const authLoading = ref(false)
const currentTitle = computed(() => String(route.meta.title || 'Visão geral'))
const links = [
  { to: '/', label: 'Visão geral', icon: LayoutDashboard }, { to: '/centros', label: 'Centros de apoio', icon: Building2 },
  { to: '/estoques', label: 'Recursos e estoques', icon: Boxes }, { to: '/necessidades', label: 'Necessidades', icon: ClipboardList },
  { to: '/transferencias', label: 'Transferências', icon: ArrowLeftRight }, { to: '/coordenadores', label: 'Coordenadores', icon: Users },
]
async function login() { authLoading.value = true; authError.value = ''; try { const result = await authService.login(email.value, password.value); authToken.set(result.accessToken); window.location.reload() } catch (e) { authError.value = e instanceof Error ? e.message : 'Falha ao entrar.' } finally { authLoading.value = false } }
function logout() { authToken.clear(); window.location.reload() }
</script>
<template><div class="app-shell"><aside id="main-sidebar" class="sidebar" :class="{ 'sidebar-open': menuOpen }" @keydown.esc="menuOpen = false"><div class="brand"><div class="brand-mark"><Route :size="25" :stroke-width="2.7"/></div><div><strong>Rota Viva</strong><small>Logística humanitária</small></div></div><nav aria-label="Navegação principal"><RouterLink v-for="link in links" :key="link.to" :to="link.to" class="nav-link" :class="{ active: route.path === link.to }" @click="menuOpen = false"><component :is="link.icon" :size="18"/><span>{{ link.label }}</span></RouterLink></nav><div class="sidebar-bottom"><CircleHelp :size="17"/> Rota Viva · Equipe 404</div></aside><div v-if="menuOpen" class="overlay" @click="menuOpen = false" aria-hidden="true"/><div class="workspace"><header class="topbar"><div class="title-line"><button class="mobile-menu" :aria-label="menuOpen ? 'Fechar menu' : 'Abrir menu'" :aria-expanded="menuOpen" aria-controls="main-sidebar" @click="menuOpen = !menuOpen"><X v-if="menuOpen" :size="22"/><Menu v-else :size="22"/></button><div><small>API ROTA VIVA</small><h1>{{ currentTitle }}</h1></div></div><div class="api-session"><span>{{ authenticated ? 'API autenticada' : 'API desconectada' }}</span><button v-if="authenticated" type="button" @click="logout">Sair</button><button v-else type="button" @click="loginOpen = !loginOpen">Entrar na API</button></div></header><form v-if="loginOpen && !authenticated" class="api-login card" @submit.prevent="login"><label>E-mail<input v-model="email" type="email" autocomplete="username" required/></label><label>Senha<input v-model="password" type="password" autocomplete="current-password" required/></label><p v-if="authError" role="alert">{{ authError }}</p><button class="button-primary" :disabled="authLoading">{{ authLoading ? 'Entrando…' : 'Entrar' }}</button></form><main><RouterView/></main></div></div></template>
