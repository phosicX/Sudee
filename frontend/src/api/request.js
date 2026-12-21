import axios from 'axios'

import { clearToken, getToken } from '@/utils/token'

const request = axios.create({
  baseURL: '/api/v1',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
})

let unauthorizedHandler = null

/** 由 main.js 注册：清除 Pinia 登录态并跳转登录页，避免 request 与 router 循环依赖。 */
export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler
}

function normalizeError(error) {
  const response = error?.response
  const payload =
    response?.data && typeof response.data === 'object' ? response.data : {}
  const normalized = new Error(
    payload.message || (response ? '请求失败，请稍后重试' : '网络异常，请稍后重试'),
  )
  normalized.code = payload.code || (response ? 'UNKNOWN_ERROR' : 'NETWORK_ERROR')
  normalized.status = response?.status ?? 0
  normalized.data = payload.data ?? null
  normalized.cause = error
  return normalized
}

request.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    if (config.headers && typeof config.headers.set === 'function') {
      config.headers.set('Authorization', `Bearer ${token}`)
    } else {
      config.headers = config.headers ?? {}
      config.headers.Authorization = `Bearer ${token}`
    }
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (
      payload &&
      typeof payload === 'object' &&
      'code' in payload &&
      'data' in payload
    ) {
      if (payload.code !== 'OK') {
        const error = new Error(payload.message || '请求失败')
        error.code = payload.code
        error.status = response.status
        error.data = payload.data ?? null
        return Promise.reject(error)
      }
      return payload.data
    }
    return payload
  },
  (error) => {
    const normalized = normalizeError(error)
    if (normalized.status === 401) {
      clearToken()
      if (typeof unauthorizedHandler === 'function') {
        try {
          unauthorizedHandler(normalized)
        } catch {
          // 未授权处理本身失败时，仍然把原始请求错误交给调用方。
        }
      }
    }
    return Promise.reject(normalized)
  },
)

export default request
