import { createRouter, createWebHistory } from 'vue-router'
import DashboardView from './views/DashboardView.vue'
import ModuleView from './views/ModuleView.vue'
import TransfersView from './views/TransfersView.vue'
import CentersView from './views/CentersView.vue'
import ResourcesView from './views/ResourcesView.vue'
import CoordinatorsView from './views/CoordinatorsView.vue'
import NeedsView from './views/NeedsView.vue'
import InventoryView from './views/InventoryView.vue'

const routes = [
  { path: '/', component: DashboardView, meta: { title: 'Visão geral' } },
  { path: '/centros', component: CentersView, meta: { title: 'Centros de apoio' } },
  { path: '/recursos', component: ResourcesView, meta: { title: 'Recursos' } },
  { path: '/coordenadores', component: CoordinatorsView, meta: { title: 'Coordenadores' } },
  { path: '/estoques', component: InventoryView, meta: { title: 'Recursos e estoques' } },
  { path: '/necessidades', component: NeedsView, meta: { title: 'Necessidades' } },
  { path: '/transferencias', component: TransfersView, meta: { title: 'Transferências' } },
  { path: '/historico', component: ModuleView, props: { title: 'Histórico', description: 'Rastreabilidade das operações. Em desenvolvimento.' } },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

export default createRouter({ history: createWebHistory(), routes })
