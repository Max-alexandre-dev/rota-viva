<script setup lang="ts">
import { computed, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ArrowLeftRight, Boxes, Building2, ClipboardList, LayoutDashboard, LogOut, Menu, Package, Route, Users, X } from 'lucide-vue-next'
import { useAuthStore } from '@/modules/auth/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const menuOpen = ref(false)
const currentTitle = computed(() => String(route.meta.title ?? 'Rota Viva'))

const links = [
  { to: '/', label: 'Visão geral', icon: LayoutDashboard },
  { to: '/centros', label: 'Centros de apoio', icon: Building2 },
  { to: '/recursos', label: 'Recursos', icon: Package },
  { to: '/estoques', label: 'Estoques', icon: Boxes },
  { to: '/necessidades', label: 'Necessidades', icon: ClipboardList },
  { to: '/transferencias', label: 'Transferências', icon: ArrowLeftRight },
  { to: '/coordenadores', label: 'Coordenadores', icon: Users },
]

function logout() {
  auth.logout()
  router.push({ name: 'login' })
}
</script>

<template>
  <div class="app-shell">
    <aside id="main-sidebar" class="sidebar" :class="{ 'sidebar-open': menuOpen }" @keydown.esc="menuOpen = false">
      <div class="brand">
        <div class="brand-mark"><Route :size="25" :stroke-width="2.7" /></div>
        <div><strong>Rota Viva</strong><small>Logística humanitária</small></div>
      </div>
      <nav aria-label="Navegação principal">
        <RouterLink v-for="link in links" :key="link.to" :to="link.to" class="nav-link" :class="{ active: route.path === link.to }" @click="menuOpen = false">
          <component :is="link.icon" :size="18" /><span>{{ link.label }}</span>
        </RouterLink>
      </nav>
      <div class="sidebar-bottom">Rota Viva · Equipe 404</div>
    </aside>
    <div v-if="menuOpen" class="overlay" aria-hidden="true" @click="menuOpen = false" />
    <div class="workspace">
      <header class="topbar">
        <div class="title-line">
          <button class="mobile-menu" type="button" :aria-label="menuOpen ? 'Fechar menu' : 'Abrir menu'" :aria-expanded="menuOpen" aria-controls="main-sidebar" @click="menuOpen = !menuOpen">
            <X v-if="menuOpen" :size="22" /><Menu v-else :size="22" />
          </button>
          <div><small>CENTRAL DE OPERAÇÕES</small><h1>{{ currentTitle }}</h1></div>
        </div>
        <div class="api-session">
          <span v-if="auth.coordinator">{{ auth.coordinator.name }}</span>
          <button type="button" @click="logout"><LogOut :size="15" /> Sair</button>
        </div>
      </header>
      <main><slot /></main>
    </div>
  </div>
</template>
