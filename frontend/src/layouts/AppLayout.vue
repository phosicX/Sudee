<script setup>
import { useRoute, useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'
import { ROLE_LABELS } from '@/utils/format'
import { USE_MOCK } from '@/config'

const props = defineProps({
  nav: { type: Array, default: () => [] },
})

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

function isActive(item) {
  if (Array.isArray(item.match)) return item.match.includes(route.name)
  return route.path === item.to
}

async function logout() {
  auth.logout()
  await router.replace({ name: 'login' })
}

async function resetMock() {
  const { resetMockData } = await import('@/mock')
  resetMockData()
  auth.clearSession()
  await router.replace({ name: 'login' })
}
</script>

<template>
  <div class="app-shell">
    <header class="app-header">
      <div class="container header-inner">
        <RouterLink class="brand" :to="auth.homePath">
          Sudee <span class="brand-accent">速递</span>
        </RouterLink>
        <nav class="nav" aria-label="主导航">
          <RouterLink
            v-for="item in props.nav"
            :key="item.label"
            :to="item.to"
            class="nav-link"
            :class="{ 'nav-link-active': isActive(item) }"
          >
            {{ item.label }}
          </RouterLink>
        </nav>
        <div class="header-user">
          <span class="nickname" :title="auth.user?.nickname">
            {{ auth.user?.nickname }}
          </span>
          <span class="badge badge-neutral">
            {{ ROLE_LABELS[auth.user?.role] ?? '' }}
          </span>
          <button class="btn btn-secondary btn-sm" type="button" @click="logout">
            退出
          </button>
        </div>
      </div>
    </header>

    <main class="container page">
      <slot />
    </main>

    <footer v-if="USE_MOCK" class="container mock-footer">
      <span>当前使用 Mock 数据，数据保存在浏览器本地。</span>
      <button class="btn btn-secondary btn-sm" type="button" @click="resetMock">
        重置 Mock 数据
      </button>
    </footer>
  </div>
</template>
