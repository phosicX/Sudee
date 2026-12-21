import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import { authApi } from '@/api/auth'
import { clearToken, getToken, setToken } from '@/utils/token'
import { roleHomePath } from '@/utils/role'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(getToken())
  const user = ref(null)
  const restored = ref(false)
  let restorePromise = null

  const isLoggedIn = computed(() => Boolean(token.value && user.value))
  const role = computed(() => user.value?.role ?? null)
  const homePath = computed(() => roleHomePath(role.value))
  const isApprovedRider = computed(
    () =>
      user.value?.role === 'RIDER' && user.value?.riderStatus === 'APPROVED',
  )

  function applySession(data) {
    token.value = data.token
    setToken(data.token)
    user.value = data.user
    restored.value = true
  }

  function clearSession() {
    token.value = null
    clearToken()
    user.value = null
    restored.value = true
  }

  async function login(payload) {
    const data = await authApi.login(payload)
    applySession(data)
    return data.user
  }

  async function register(payload) {
    const data = await authApi.register(payload)
    applySession(data)
    return data.user
  }

  /** 应用启动时用本地 token 调用 /auth/me 恢复登录态，只执行一次。 */
  async function restore() {
    if (restored.value) return
    if (restorePromise) return restorePromise
    restorePromise = (async () => {
      if (!token.value) {
        restored.value = true
        return
      }
      try {
        user.value = await authApi.me()
      } catch (error) {
        // 只有鉴权失败才清除登录态；启动时的临时网络错误保留 token，刷新后可重试。
        if (error?.status === 401 || error?.status === 403) {
          clearSession()
        }
      } finally {
        restored.value = true
        restorePromise = null
      }
    })()
    return restorePromise
  }

  function logout() {
    clearSession()
  }

  return {
    token,
    user,
    restored,
    isLoggedIn,
    role,
    homePath,
    isApprovedRider,
    login,
    register,
    restore,
    logout,
    clearSession,
  }
})
