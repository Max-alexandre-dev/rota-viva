import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/modules/auth/stores/auth'

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    public?: boolean
  }
}

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/modules/auth/views/LoginView.vue'), meta: { title: 'Entrar', public: true } },
    { path: '/cadastro', name: 'register', component: () => import('@/modules/auth/views/RegisterView.vue'), meta: { title: 'Criar conta', public: true } },
    { path: '/', name: 'dashboard', component: () => import('@/modules/dashboard/views/DashboardView.vue'), meta: { title: 'Visão geral' } },
    { path: '/centros', name: 'centers', component: () => import('@/modules/centers/views/CentersView.vue'), meta: { title: 'Centros de apoio' } },
    { path: '/recursos', name: 'resources', component: () => import('@/modules/resources/views/ResourcesView.vue'), meta: { title: 'Recursos' } },
    { path: '/estoques', name: 'inventory', component: () => import('@/modules/inventory/views/InventoryView.vue'), meta: { title: 'Estoques' } },
    { path: '/necessidades', name: 'needs', component: () => import('@/modules/needs/views/NeedsView.vue'), meta: { title: 'Necessidades' } },
    { path: '/transferencias', name: 'transfers', component: () => import('@/modules/transfers/views/TransfersView.vue'), meta: { title: 'Transferências' } },
    { path: '/coordenadores', name: 'coordinators', component: () => import('@/modules/coordinators/views/CoordinatorsView.vue'), meta: { title: 'Coordenadores' } },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})

router.beforeEach(to => {
  const auth = useAuthStore()
  if (!to.meta.public && !auth.isAuthenticated) {
    return { name: 'login', query: to.fullPath !== '/' ? { redirect: to.fullPath } : {} }
  }
  if (to.meta.public && auth.isAuthenticated) return { name: 'dashboard' }
})

router.afterEach(to => {
  document.title = `${to.meta.title ?? 'Rota Viva'} | Rota Viva`
})

export default router
