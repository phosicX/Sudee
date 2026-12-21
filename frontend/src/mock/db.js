import { formatDateTime } from './time.js'

export const MOCK_DB_VERSION = 2
export const MOCK_DB_STORAGE_KEY = 'sudee_mock_db'

const SEED_PASSWORD = '123456'

/**
 * Mock 只用于本地演示，这里用简单哈希避免把明文密码写入 localStorage。
 * 它不是安全哈希，不能用于真实账号系统。
 */
export function hashPassword(password) {
  let hash = 2166136261
  for (let index = 0; index < password.length; index += 1) {
    hash ^= password.charCodeAt(index)
    hash = Math.imul(hash, 16777619)
  }
  return `mock-${(hash >>> 0).toString(16).padStart(8, '0')}`
}

function seedUser(id, phone, nickname, role, senderType, riderStatus, createdAt) {
  return {
    id,
    phone,
    passwordHash: hashPassword(SEED_PASSWORD),
    nickname,
    role,
    senderType,
    riderStatus,
    status: 'ACTIVE',
    createdAt,
    updatedAt: createdAt,
  }
}

/**
 * 与 docs/spec/data-model.md 第 5 节保持一致的演示账号与初始状态。
 * 浏览器环境会把 Mock 状态持久化到 localStorage，以便刷新后恢复登录态与订单。
 */
export function createSeedState(now = new Date()) {
  const createdAt = formatDateTime(now)
  return {
    version: MOCK_DB_VERSION,
    nextUserId: 6,
    nextOrderId: 1,
    users: [
      seedUser(1, '13800000000', '平台管理员', 'ADMIN', null, null, createdAt),
      seedUser(2, '13800000001', '张三', 'SENDER', 'INDIVIDUAL', null, createdAt),
      seedUser(3, '13800000002', '李四便利店', 'SENDER', 'MERCHANT', null, createdAt),
      seedUser(4, '13800000003', '骑手小王', 'RIDER', null, 'APPROVED', createdAt),
      seedUser(5, '13800000004', '骑手待审核', 'RIDER', null, 'PENDING', createdAt),
    ],
    orders: [],
  }
}

export function createBrowserStorage() {
  if (typeof window === 'undefined') return null
  try {
    const storage = window.localStorage
    if (!storage) return null
    return {
      getItem: (key) => storage.getItem(key),
      setItem: (key, value) => storage.setItem(key, value),
      removeItem: (key) => storage.removeItem(key),
    }
  } catch {
    return null
  }
}

export function loadState(storage) {
  if (!storage) return null
  try {
    const raw = storage.getItem(MOCK_DB_STORAGE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw)
    if (
      !parsed ||
      parsed.version !== MOCK_DB_VERSION ||
      !Array.isArray(parsed.users) ||
      !Array.isArray(parsed.orders)
    ) {
      return null
    }
    if (!Number.isInteger(parsed.nextUserId) || !Number.isInteger(parsed.nextOrderId)) {
      return null
    }
    return parsed
  } catch {
    return null
  }
}

export function saveState(storage, state) {
  if (!storage) return
  try {
    storage.setItem(MOCK_DB_STORAGE_KEY, JSON.stringify(state))
  } catch {
    // 本地存储不可用或配额不足时，继续使用内存中的数据。
  }
}

export function clearState(storage) {
  if (!storage) return
  try {
    storage.removeItem(MOCK_DB_STORAGE_KEY)
  } catch {
    // 忽略清理失败。
  }
}
