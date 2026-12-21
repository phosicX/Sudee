export const ROLE_LABELS = {
  SENDER: '寄件人',
  RIDER: '骑手',
  ADMIN: '管理员',
}

export const SENDER_TYPE_LABELS = {
  INDIVIDUAL: '个人寄件人',
  MERCHANT: '商户寄件人',
}

export const RIDER_STATUS_LABELS = {
  PENDING: '待审核',
  APPROVED: '已通过',
  REJECTED: '已拒绝',
}

export const USER_STATUS_LABELS = {
  ACTIVE: '正常',
  DISABLED: '已禁用',
}

export const ORDER_STATUS_LABELS = {
  PENDING_PAYMENT: '待支付',
  WAITING_RIDER: '待接单',
  ACCEPTED: '已接单',
  PICKED_UP: '配送中',
  DELIVERED: '已送达',
  COMPLETED: '已完成',
  CANCELLED: '已取消',
}

export const PAYMENT_STATUS_LABELS = {
  UNPAID: '未支付',
  PAID: '已支付',
  REFUNDED: '已退款',
}

export const ITEM_CATEGORY_LABELS = {
  DOCUMENT: '文件 / 证件',
  FOOD: '食品 / 生鲜',
  DAILY: '日用品',
  OTHER: '其他',
}

export const ORDER_STATUS_OPTIONS = Object.entries(ORDER_STATUS_LABELS).map(
  ([value, label]) => ({ value, label }),
)

export const ITEM_CATEGORY_OPTIONS = Object.entries(ITEM_CATEGORY_LABELS).map(
  ([value, label]) => ({ value, label }),
)

export const ROLE_OPTIONS = Object.entries(ROLE_LABELS).map(([value, label]) => ({
  value,
  label,
}))

export const RIDER_STATUS_OPTIONS = Object.entries(RIDER_STATUS_LABELS).map(
  ([value, label]) => ({ value, label }),
)

export const USER_STATUS_OPTIONS = Object.entries(USER_STATUS_LABELS).map(
  ([value, label]) => ({ value, label }),
)

export function formatAmount(cents) {
  const value = Number(cents)
  if (!Number.isFinite(value)) return '¥0.00'
  return `¥${(value / 100).toFixed(2)}`
}

export function formatWeight(weightKg) {
  const value = Number(weightKg)
  if (!Number.isFinite(value)) return '-'
  return `${Number(value.toFixed(2))} kg`
}
