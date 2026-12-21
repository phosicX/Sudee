import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'
import { useAuthStore } from './stores/auth'
import { setUnauthorizedHandler } from './api/request'
import { USE_MOCK } from './config'
import './style.css'

async function bootstrap() {
  const app = createApp(App)
  const pinia = createPinia()
  app.use(pinia)

  if (USE_MOCK) {
    const { setupMock } = await import('./mock')
    setupMock()
  }

  const auth = useAuthStore(pinia)
  await auth.restore()

  setUnauthorizedHandler(() => {
    auth.clearSession()
    const current = router.currentRoute.value
    if (current.name === 'login' || current.name === 'register') return
    router.replace({ name: 'login', query: { redirect: current.fullPath } })
  })

  app.use(router)
  app.mount('#app')
}

bootstrap()
