import { createRouter, createWebHistory } from 'vue-router'
import DashboardView from './views/DashboardView.vue'
import ModuleView from './views/ModuleView.vue'
import TransfersView from './views/TransfersView.vue'
import CentersView from './views/CentersView.vue'
import ResourcesView from './views/ResourcesView.vue'
import CoordinatorsView from './views/CoordinatorsView.vue'

const routes = [
  { path: '/', component: DashboardView, meta: { title: 'Visão geral' } },
  { path: '/centros', component: CentersView, meta: { title: 'Centros de apoio' } },
  { path: '/recursos', component: ResourcesView, meta: { title: 'Recursos' } },
  { path: '/coordenadores', component: CoordinatorsView, meta: { title: 'Coordenadores' } },
  { path: '/estoques', component: ModuleView, props: { title: 'Recursos e estoques', description: 'Controle de saldos físicos, reservas e movimentações. Em desenvolvimento.' } },
  { path: '/necessidades', component: ModuleView, props: { title: 'Necessidades', description: 'Metas e prioridades por centro. Em desenvolvimento.' } },
  { path: '/transferencias', component: TransfersView, meta: { title: 'Transferências' } },
  { path: '/voluntarios', component: ModuleView, props: { title: 'Voluntários', description: 'Cadastro e missões de transporte. Etapa seguinte do MVP.' } },
  { path: '/historico', component: ModuleView, props: { title: 'Histórico', description: 'Rastreabilidade das operações. Em desenvolvimento.' } },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

export default createRouter({ history: createWebHistory(), routes })
