import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { onUnauthorized } from './shared/api/httpClient'
import { useAuthStore } from './modules/auth/stores/auth'
import './shared/styles/main.css'

const app = createApp(App).use(createPinia()).use(router)

onUnauthorized(() => {
  useAuthStore().logout()
  const current = router.currentRoute.value
  if (!current.meta.public) router.push({ name: 'login', query: { redirect: current.fullPath, expired: '1' } })
})

app.mount('#app')
