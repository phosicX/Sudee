export const ROLE_HOME = {
  SENDER: '/sender',
  RIDER: '/rider',
  ADMIN: '/admin',
}

export function roleHomePath(role) {
  return ROLE_HOME[role] ?? '/login'
}

export function safeRedirectPath(value) {
  if (typeof value !== 'string') return null
  if (!value.startsWith('/') || value.startsWith('//')) return null
  return value
}
