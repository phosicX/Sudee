import {
  createSeedState,
  clearState,
  hashPassword,
  loadState,
  saveState,
} from './db.js'
import { MockApiError, validationError } from './errors.js'
import { DISTRICTS, calculateQuote } from './pricing.js'
import { formatDateTime, parseDateTime } from './time.js'

const TOKEN_TTL_MS = 24 * 60 * 60 * 1000
const PHONE_PATTERN = /^1[3-9]\d{9}$/
const SENDER_TYPES = ['INDIVIDUAL', 'MERCHANT']
const ORDER_STATUSES = [
  'PENDING_PAYMENT',
  'WAITING_RIDER',
  'ACCEPTED',
  'PICKED_UP',
  'DELIVERED',
  'COMPLETED',
  'CANCELLED',
]
const ITEM_CATEGORIES = ['DOCUMENT', 'FOOD', 'DAILY', 'OTHER']
const ROLES = ['SENDER', 'RIDER', 'ADMIN']
const USER_STATUSES = ['ACTIVE', 'DISABLED']
const RIDER_STATUSES = ['PENDING', 'APPROVED', 'REJECTED']
const REVIEW_DECISIONS = ['APPROVED', 'REJECTED']

function isPlainObject(value) {
  return value !== null && typeof value === 'object' && !Array.isArray(value)
}

function getHeader(headers, name) {
  if (!headers) return undefined
  const target = name.toLowerCase()
  for (const [key, value] of Object.entries(headers)) {
    if (key.toLowerCase() === target) {
      return Array.isArray(value) ? value[0] : value
    }
  }
  return undefined
}

function validation(message) {
  return validationError(message)
}

function requireObject(body) {
  if (!isPlainObject(body)) throw validation('请求体格式不正确')
  return body
}

function requirePhone(value, label = '手机号') {
  if (typeof value !== 'string' || !PHONE_PATTERN.test(value)) {
    throw validation(`${label}格式不正确`)
  }
  return value
}

function requirePassword(value) {
  if (typeof value !== 'string') throw validation('密码格式不正确')
  if (value.length < 6 || value.length > 32) {
    throw validation('密码长度必须为 6–32 位')
  }
  return value
}

function requireText(value, label, { min = 1, max = 200 } = {}) {
  if (typeof value !== 'string') throw validation(`${label}必须是字符串`)
  if (value.length < min || value.length > max) {
    throw validation(`${label}长度必须为 ${min}–${max} 个字符`)
  }
  if (min >= 1 && value.trim().length === 0) {
    throw validation(`${label}不能为空`)
  }
  return value
}

function optionalText(value, label, { max = 200 } = {}) {
  if (value === undefined || value === null) return null
  if (typeof value !== 'string') throw validation(`${label}必须是字符串`)
  if (value.length > max) throw validation(`${label}不能超过 ${max} 个字符`)
  return value.trim() === '' ? null : value
}

function requireWeight(value) {
  if (typeof value !== 'number' || !Number.isFinite(value)) {
    throw validation('重量必须是数字')
  }
  if (value < 0.1 || value > 50) {
    throw validation('重量必须在 0.1 到 50 kg 之间')
  }
  if (Math.abs(value * 100 - Math.round(value * 100)) > 1e-9) {
    throw validation('重量最多保留两位小数')
  }
  return value
}

function requireDistrictId(value, label) {
  if (!Number.isInteger(value)) throw validation(`${label}不正确`)
  const district = DISTRICTS.find((item) => item.id === value)
  if (!district) {
    throw new MockApiError(404, 'DISTRICT_NOT_FOUND', '区域不存在')
  }
  return district
}

function parsePositiveInt(raw, fallback, name) {
  if (raw === null || raw === undefined || raw === '') return fallback
  if (!/^\d+$/.test(String(raw))) throw validation(`${name} 必须是正整数`)
  const value = Number(raw)
  if (!Number.isInteger(value) || value < 1) {
    throw validation(`${name} 必须是正整数`)
  }
  return value
}

function parsePagination(query) {
  const page = parsePositiveInt(query.get('page'), 1, 'page')
  const size = parsePositiveInt(query.get('size'), 10, 'size')
  if (size > 50) throw validation('size 不能超过 50')
  return { page, size }
}

function parseOrderStatusFilter(query) {
  const status = query.get('status')
  if (status === null || status === '') return null
  if (!ORDER_STATUSES.includes(status)) {
    throw validation('订单状态不正确')
  }
  return status
}

function parseEnumFilter(query, name, allowed, label) {
  const value = query.get(name)
  if (value === null || value === '') return null
  if (!allowed.includes(value)) {
    throw validation(`${label}参数不正确`)
  }
  return value
}

function parseKeywordFilter(query) {
  const keyword = query.get('keyword')
  if (keyword === null || keyword === '') return null
  if (keyword.length > 50) {
    throw validation('keyword 不能超过 50 个字符')
  }
  const trimmed = keyword.trim()
  return trimmed === '' ? null : trimmed
}

function paginate(items, page, size) {
  const start = (page - 1) * size
  return {
    items: items.slice(start, start + size),
    total: items.length,
    page,
    size,
  }
}

function parseBody(body) {
  if (body === undefined || body === null || body === '') return {}
  if (typeof body === 'string') {
    try {
      return JSON.parse(body)
    } catch {
      throw validation('请求体不是合法的 JSON')
    }
  }
  return body
}

function publicUser(user) {
  return {
    id: user.id,
    phone: user.phone,
    nickname: user.nickname,
    role: user.role,
    senderType: user.senderType ?? null,
    riderStatus: user.riderStatus ?? null,
    status: user.status,
    createdAt: user.createdAt,
  }
}

function districtOf(districtId) {
  const district = DISTRICTS.find((item) => item.id === districtId)
  return district ? { id: district.id, name: district.name } : null
}

function serializeOrder(state, order) {
  const sender = state.users.find((user) => user.id === order.senderId)
  const rider =
    order.riderId === null || order.riderId === undefined
      ? null
      : state.users.find((user) => user.id === order.riderId)
  return {
    id: order.id,
    status: order.status,
    paymentStatus: order.paymentStatus,
    senderId: order.senderId,
    senderNickname: sender?.nickname ?? '',
    senderPhone: sender?.phone ?? '',
    riderId: order.riderId ?? null,
    riderNickname: rider?.nickname ?? null,
    riderPhone: rider?.phone ?? null,
    pickupDistrict: districtOf(order.pickupDistrictId),
    pickupAddress: order.pickupAddress,
    pickupContact: order.pickupContact,
    pickupPhone: order.pickupPhone,
    deliveryDistrict: districtOf(order.deliveryDistrictId),
    deliveryAddress: order.deliveryAddress,
    receiverName: order.receiverName,
    receiverPhone: order.receiverPhone,
    itemCategory: order.itemCategory,
    itemDescription: order.itemDescription,
    weightKg: order.weightKg,
    expectedPickupTime: order.expectedPickupTime ?? null,
    note: order.note ?? null,
    distanceKm: order.distanceKm,
    distanceFee: order.distanceFee,
    weightFee: order.weightFee,
    totalAmount: order.totalAmount,
    paidAt: order.paidAt ?? null,
    refundedAt: order.refundedAt ?? null,
    acceptedAt: order.acceptedAt ?? null,
    pickedUpAt: order.pickedUpAt ?? null,
    deliveredAt: order.deliveredAt ?? null,
    completedAt: order.completedAt ?? null,
    cancelledAt: order.cancelledAt ?? null,
    cancelledBy: order.cancelledBy ?? null,
    cancelReason: order.cancelReason ?? null,
    createdAt: order.createdAt,
    updatedAt: order.updatedAt,
  }
}

function serializeHallItem(order) {
  return {
    id: order.id,
    status: order.status,
    pickupDistrict: districtOf(order.pickupDistrictId),
    deliveryDistrict: districtOf(order.deliveryDistrictId),
    distanceKm: order.distanceKm,
    weightKg: order.weightKg,
    itemCategory: order.itemCategory,
    itemDescription: order.itemDescription,
    expectedPickupTime: order.expectedPickupTime ?? null,
    totalAmount: order.totalAmount,
    createdAt: order.createdAt,
  }
}

export function createMockServer({ storage = null, now = () => new Date() } = {}) {
  let state = loadState(storage)
  if (!state) {
    state = createSeedState(now())
    saveState(storage, state)
  }

  const currentNow = () => {
    const value = now()
    return value instanceof Date ? value : new Date(value)
  }
  const nowText = () => formatDateTime(currentNow())
  const commit = () => saveState(storage, state)

  function issueToken(user) {
    const expiresAt = currentNow().getTime() + TOKEN_TTL_MS
    return `mock.${user.id}.${expiresAt}`
  }

  function parseToken(token) {
    const parts = String(token).split('.')
    if (parts.length !== 3 || parts[0] !== 'mock') return null
    const userId = Number(parts[1])
    const expiresAt = Number(parts[2])
    if (!Number.isInteger(userId) || !Number.isFinite(expiresAt)) return null
    if (expiresAt <= currentNow().getTime()) return null
    return userId
  }

  function authenticate(request) {
    const header = getHeader(request.headers, 'authorization')
    if (typeof header !== 'string') {
      throw new MockApiError(401, 'UNAUTHORIZED', '请先登录')
    }
    const match = /^Bearer\s+(.+)$/i.exec(header.trim())
    if (!match) throw new MockApiError(401, 'UNAUTHORIZED', '请先登录')
    const userId = parseToken(match[1])
    if (userId === null) throw new MockApiError(401, 'UNAUTHORIZED', '请先登录')
    const user = state.users.find((item) => item.id === userId)
    if (!user) throw new MockApiError(401, 'UNAUTHORIZED', '请先登录')
    if (user.status === 'DISABLED') {
      throw new MockApiError(403, 'ACCOUNT_DISABLED', '账号已被禁用')
    }
    return user
  }

  function requireSender(user) {
    if (user.role !== 'SENDER') {
      throw new MockApiError(403, 'FORBIDDEN', '无权执行该操作')
    }
  }

  function requireRider(user) {
    if (user.role !== 'RIDER') {
      throw new MockApiError(403, 'FORBIDDEN', '无权执行该操作')
    }
  }

  function requireApprovedRider(user) {
    requireRider(user)
    if (user.riderStatus !== 'APPROVED') {
      throw new MockApiError(403, 'RIDER_NOT_APPROVED', '骑手尚未通过审核')
    }
  }

  function requireAdmin(user) {
    if (user.role !== 'ADMIN') throw forbidden()
  }

  function findOrderById(orderId) {
    const order = state.orders.find((item) => item.id === orderId)
    if (!order) throw new MockApiError(404, 'ORDER_NOT_FOUND', '订单不存在')
    return order
  }

  function stateConflict() {
    return new MockApiError(409, 'ORDER_STATE_CONFLICT', '当前订单状态不允许该操作')
  }

  function forbidden() {
    return new MockApiError(403, 'FORBIDDEN', '无权执行该操作')
  }

  function requireSenderOwnership(user, order) {
    if (order.senderId !== user.id) throw forbidden()
  }

  function requireRiderOwnership(user, order) {
    if (order.riderId !== user.id) throw forbidden()
  }

  function register({ body }) {
    const payload = requireObject(body)
    const phone = requirePhone(payload.phone)
    const password = requirePassword(payload.password)
    const nickname = requireText(payload.nickname, '昵称', { min: 1, max: 50 })
    if (payload.role !== 'SENDER' && payload.role !== 'RIDER') {
      throw validation('角色只能是 SENDER 或 RIDER')
    }
    let senderType = null
    if (payload.role === 'SENDER') {
      if (!SENDER_TYPES.includes(payload.senderType)) {
        throw validation('寄件人类型不正确')
      }
      senderType = payload.senderType
    } else if (payload.senderType !== undefined) {
      throw validation('骑手注册不能传入寄件人类型')
    }
    if (state.users.some((user) => user.phone === phone)) {
      throw new MockApiError(409, 'PHONE_ALREADY_REGISTERED', '手机号已注册')
    }
    const timestamp = nowText()
    const user = {
      id: state.nextUserId++,
      phone,
      passwordHash: hashPassword(password),
      nickname,
      role: payload.role,
      senderType,
      riderStatus: payload.role === 'RIDER' ? 'PENDING' : null,
      status: 'ACTIVE',
      createdAt: timestamp,
      updatedAt: timestamp,
    }
    state.users.push(user)
    commit()
    return { token: issueToken(user), user: publicUser(user) }
  }

  function login({ body }) {
    const payload = requireObject(body)
    const phone = requirePhone(payload.phone)
    const password = requirePassword(payload.password)
    const user = state.users.find((item) => item.phone === phone)
    if (!user || user.passwordHash !== hashPassword(password)) {
      throw new MockApiError(401, 'INVALID_CREDENTIALS', '手机号或密码错误')
    }
    if (user.status === 'DISABLED') {
      throw new MockApiError(403, 'ACCOUNT_DISABLED', '账号已被禁用')
    }
    return { token: issueToken(user), user: publicUser(user) }
  }

  function getMe({ request }) {
    return publicUser(authenticate(request))
  }

  function listDistricts() {
    return DISTRICTS.map(({ id, name }) => ({ id, name }))
  }

  function quoteOrder({ request, body }) {
    const user = authenticate(request)
    requireSender(user)
    const payload = requireObject(body)
    const pickup = requireDistrictId(payload.pickupDistrictId, '取件区域')
    const delivery = requireDistrictId(payload.deliveryDistrictId, '收件区域')
    const weightKg = requireWeight(payload.weightKg)
    return calculateQuote(pickup, delivery, weightKg)
  }

  function createOrder({ request, body }) {
    const user = authenticate(request)
    requireSender(user)
    const payload = requireObject(body)
    const pickup = requireDistrictId(payload.pickupDistrictId, '取件区域')
    const delivery = requireDistrictId(payload.deliveryDistrictId, '收件区域')
    const pickupAddress = requireText(payload.pickupAddress, '取件地址', {
      min: 1,
      max: 200,
    })
    const pickupContact = requireText(payload.pickupContact, '取件联系人', {
      min: 1,
      max: 50,
    })
    const pickupPhone = requirePhone(payload.pickupPhone, '取件电话')
    const deliveryAddress = requireText(payload.deliveryAddress, '收件地址', {
      min: 1,
      max: 200,
    })
    const receiverName = requireText(payload.receiverName, '收件人姓名', {
      min: 1,
      max: 50,
    })
    const receiverPhone = requirePhone(payload.receiverPhone, '收件人电话')
    if (!ITEM_CATEGORIES.includes(payload.itemCategory)) {
      throw validation('物品类别不正确')
    }
    const itemDescription = requireText(payload.itemDescription, '物品描述', {
      min: 1,
      max: 200,
    })
    const weightKg = requireWeight(payload.weightKg)
    let expectedPickupTime = null
    if (
      payload.expectedPickupTime !== undefined &&
      payload.expectedPickupTime !== null &&
      payload.expectedPickupTime !== ''
    ) {
      const parsed = parseDateTime(payload.expectedPickupTime)
      if (!parsed) throw validation('预约取件时间格式不正确')
      if (parsed.getTime() <= currentNow().getTime()) {
        throw validation('预约取件时间必须晚于当前时间')
      }
      expectedPickupTime = payload.expectedPickupTime
    }
    const note = optionalText(payload.note, '备注', { max: 200 })
    const quote = calculateQuote(pickup, delivery, weightKg)
    const timestamp = nowText()
    const order = {
      id: state.nextOrderId++,
      senderId: user.id,
      riderId: null,
      pickupDistrictId: pickup.id,
      deliveryDistrictId: delivery.id,
      pickupAddress,
      pickupContact,
      pickupPhone,
      deliveryAddress,
      receiverName,
      receiverPhone,
      itemCategory: payload.itemCategory,
      itemDescription,
      weightKg,
      expectedPickupTime,
      note,
      distanceKm: quote.distanceKm,
      distanceFee: quote.distanceFee,
      weightFee: quote.weightFee,
      totalAmount: quote.totalAmount,
      status: 'PENDING_PAYMENT',
      paymentStatus: 'UNPAID',
      paidAt: null,
      refundedAt: null,
      acceptedAt: null,
      pickedUpAt: null,
      deliveredAt: null,
      completedAt: null,
      cancelledAt: null,
      cancelledBy: null,
      cancelReason: null,
      createdAt: timestamp,
      updatedAt: timestamp,
    }
    state.orders.push(order)
    commit()
    return serializeOrder(state, order)
  }

  function listOrders({ request, query }) {
    const user = authenticate(request)
    let orders
    if (user.role === 'SENDER') {
      orders = state.orders.filter((order) => order.senderId === user.id)
    } else if (user.role === 'RIDER') {
      orders = state.orders.filter((order) => order.riderId === user.id)
    } else {
      throw forbidden()
    }
    const status = parseOrderStatusFilter(query)
    if (status) orders = orders.filter((order) => order.status === status)
    const { page, size } = parsePagination(query)
    const sorted = [...orders].sort(
      (left, right) =>
        right.createdAt.localeCompare(left.createdAt) || right.id - left.id,
    )
    return paginate(
      sorted.map((order) => serializeOrder(state, order)),
      page,
      size,
    )
  }

  function getOrder({ request, id }) {
    const user = authenticate(request)
    const order = findOrderById(id)
    if (user.role === 'SENDER') {
      requireSenderOwnership(user, order)
    } else if (user.role === 'RIDER') {
      requireRiderOwnership(user, order)
    } else if (user.role !== 'ADMIN') {
      throw forbidden()
    }
    return serializeOrder(state, order)
  }

  function payOrder({ request, id }) {
    const user = authenticate(request)
    requireSender(user)
    const order = findOrderById(id)
    requireSenderOwnership(user, order)
    if (order.paymentStatus === 'PAID' && order.status !== 'CANCELLED') {
      return serializeOrder(state, order)
    }
    if (order.paymentStatus === 'REFUNDED' || order.status === 'CANCELLED') {
      throw stateConflict()
    }
    if (order.status !== 'PENDING_PAYMENT' || order.paymentStatus !== 'UNPAID') {
      throw stateConflict()
    }
    const timestamp = nowText()
    order.status = 'WAITING_RIDER'
    order.paymentStatus = 'PAID'
    order.paidAt = timestamp
    order.updatedAt = timestamp
    commit()
    return serializeOrder(state, order)
  }

  function cancelOrder({ request, body, id }) {
    const user = authenticate(request)
    requireSender(user)
    const order = findOrderById(id)
    requireSenderOwnership(user, order)
    const payload = requireObject(body)
    let cancelReason = null
    if (payload.reason !== undefined && payload.reason !== null) {
      if (typeof payload.reason !== 'string') {
        throw validation('取消原因必须是字符串')
      }
      if (payload.reason.length > 200) {
        throw validation('取消原因不能超过 200 个字符')
      }
      cancelReason = payload.reason.trim() === '' ? null : payload.reason
    }
    if (order.status !== 'PENDING_PAYMENT' && order.status !== 'WAITING_RIDER') {
      throw stateConflict()
    }
    const timestamp = nowText()
    order.status = 'CANCELLED'
    order.cancelledAt = timestamp
    order.cancelledBy = user.id
    order.cancelReason = cancelReason
    order.updatedAt = timestamp
    if (order.paymentStatus === 'PAID') {
      order.paymentStatus = 'REFUNDED'
      order.refundedAt = timestamp
    }
    commit()
    return serializeOrder(state, order)
  }

  function confirmOrder({ request, id }) {
    const user = authenticate(request)
    requireSender(user)
    const order = findOrderById(id)
    requireSenderOwnership(user, order)
    if (order.status !== 'DELIVERED') throw stateConflict()
    const timestamp = nowText()
    order.status = 'COMPLETED'
    order.completedAt = timestamp
    order.updatedAt = timestamp
    commit()
    return serializeOrder(state, order)
  }

  function listHall({ request, query }) {
    const user = authenticate(request)
    requireApprovedRider(user)
    const { page, size } = parsePagination(query)
    const orders = state.orders
      .filter((order) => order.status === 'WAITING_RIDER')
      .sort(
        (left, right) =>
          left.createdAt.localeCompare(right.createdAt) || left.id - right.id,
      )
    return paginate(orders.map(serializeHallItem), page, size)
  }

  function grabOrderFor(user, order) {
    if (order.status !== 'WAITING_RIDER') {
      throw new MockApiError(
        409,
        'ORDER_ALREADY_TAKEN',
        '订单已被其他骑手抢走或已取消',
      )
    }
    const timestamp = nowText()
    order.riderId = user.id
    order.status = 'ACCEPTED'
    order.acceptedAt = timestamp
    order.updatedAt = timestamp
    commit()
    return serializeOrder(state, order)
  }

  function grabOrder({ request, id }) {
    const user = authenticate(request)
    requireApprovedRider(user)
    const order = findOrderById(id)
    return grabOrderFor(user, order)
  }

  function pickupOrderFor(order) {
    if (order.status !== 'ACCEPTED') throw stateConflict()
    const timestamp = nowText()
    order.status = 'PICKED_UP'
    order.pickedUpAt = timestamp
    order.updatedAt = timestamp
    commit()
    return serializeOrder(state, order)
  }

  function pickupOrder({ request, id }) {
    const user = authenticate(request)
    requireRider(user)
    const order = findOrderById(id)
    requireRiderOwnership(user, order)
    if (user.riderStatus !== 'APPROVED') throw forbidden()
    return pickupOrderFor(order)
  }

  function deliverOrderFor(order) {
    if (order.status !== 'PICKED_UP') throw stateConflict()
    const timestamp = nowText()
    order.status = 'DELIVERED'
    order.deliveredAt = timestamp
    order.updatedAt = timestamp
    commit()
    return serializeOrder(state, order)
  }

  function deliverOrder({ request, id }) {
    const user = authenticate(request)
    requireRider(user)
    const order = findOrderById(id)
    requireRiderOwnership(user, order)
    if (user.riderStatus !== 'APPROVED') throw forbidden()
    return deliverOrderFor(order)
  }

  function getMyEarnings({ request }) {
    const user = authenticate(request)
    requireRider(user)
    if (user.riderStatus !== 'APPROVED') {
      return { completedOrderCount: 0, totalEarnings: 0 }
    }
    const completed = state.orders.filter(
      (order) => order.riderId === user.id && order.status === 'COMPLETED',
    )
    return {
      completedOrderCount: completed.length,
      totalEarnings: completed.reduce(
        (sum, order) => sum + order.totalAmount,
        0,
      ),
    }
  }

  function adminListUsers({ request, query }) {
    const admin = authenticate(request)
    requireAdmin(admin)
    const role = parseEnumFilter(query, 'role', ROLES, '角色')
    const status = parseEnumFilter(query, 'status', USER_STATUSES, '账号状态')
    const riderStatus = parseEnumFilter(
      query,
      'riderStatus',
      RIDER_STATUSES,
      '骑手审核状态',
    )
    const keyword = parseKeywordFilter(query)
    const { page, size } = parsePagination(query)

    let users = state.users
    if (role) users = users.filter((user) => user.role === role)
    if (status) users = users.filter((user) => user.status === status)
    if (riderStatus) {
      users = users.filter((user) => user.riderStatus === riderStatus)
    }
    if (keyword) {
      const lowered = keyword.toLowerCase()
      users = users.filter(
        (user) =>
          user.phone.includes(keyword) ||
          user.nickname.toLowerCase().includes(lowered),
      )
    }
    const sorted = [...users].sort(
      (left, right) =>
        right.createdAt.localeCompare(left.createdAt) || right.id - left.id,
    )
    return paginate(sorted.map(publicUser), page, size)
  }

  function adminUpdateUserStatus({ request, body, id }) {
    const admin = authenticate(request)
    requireAdmin(admin)
    const payload = requireObject(body)
    if (!USER_STATUSES.includes(payload.status)) {
      throw validation('账号状态不正确')
    }
    const target = state.users.find((user) => user.id === id)
    if (!target) throw new MockApiError(404, 'USER_NOT_FOUND', '用户不存在')
    if (target.role === 'ADMIN' && payload.status === 'DISABLED') {
      throw new MockApiError(
        409,
        'CANNOT_DISABLE_ADMIN',
        '不能禁用管理员账号',
      )
    }
    target.status = payload.status
    target.updatedAt = nowText()
    commit()
    return publicUser(target)
  }

  function adminReviewRider({ request, body, id }) {
    const admin = authenticate(request)
    requireAdmin(admin)
    const payload = requireObject(body)
    if (!REVIEW_DECISIONS.includes(payload.decision)) {
      throw validation('审核决定不正确')
    }
    const target = state.users.find((user) => user.id === id)
    if (!target) throw new MockApiError(404, 'USER_NOT_FOUND', '用户不存在')
    if (target.role !== 'RIDER' || target.riderStatus !== 'PENDING') {
      throw new MockApiError(
        409,
        'RIDER_NOT_PENDING',
        '审核对象不是待审核骑手',
      )
    }
    target.riderStatus = payload.decision
    target.updatedAt = nowText()
    commit()
    return publicUser(target)
  }

  function adminListOrders({ request, query }) {
    const admin = authenticate(request)
    requireAdmin(admin)
    const status = parseOrderStatusFilter(query)
    const { page, size } = parsePagination(query)
    let orders = state.orders
    if (status) orders = orders.filter((order) => order.status === status)
    const sorted = [...orders].sort(
      (left, right) =>
        right.createdAt.localeCompare(left.createdAt) || right.id - left.id,
    )
    return paginate(
      sorted.map((order) => serializeOrder(state, order)),
      page,
      size,
    )
  }

  function adminCancelOrder({ request, body, id }) {
    const admin = authenticate(request)
    requireAdmin(admin)
    const order = findOrderById(id)
    const payload = requireObject(body)
    const cancelReason = requireText(payload.reason, '取消原因', {
      min: 1,
      max: 200,
    })
    if (order.status === 'COMPLETED' || order.status === 'CANCELLED') {
      throw stateConflict()
    }
    const timestamp = nowText()
    order.status = 'CANCELLED'
    order.cancelledAt = timestamp
    order.cancelledBy = admin.id
    order.cancelReason = cancelReason
    order.updatedAt = timestamp
    if (order.paymentStatus === 'PAID') {
      order.paymentStatus = 'REFUNDED'
      order.refundedAt = timestamp
    }
    commit()
    return serializeOrder(state, order)
  }

  function adminGetStats({ request }) {
    const admin = authenticate(request)
    requireAdmin(admin)
    const orderStatusCounts = Object.fromEntries(
      ORDER_STATUSES.map((status) => [status, 0]),
    )
    for (const order of state.orders) {
      if (order.status in orderStatusCounts) {
        orderStatusCounts[order.status] += 1
      }
    }
    const orderTotalCount = state.orders.length
    const completedCount = orderStatusCounts.COMPLETED
    const completionRate =
      orderTotalCount === 0
        ? 0
        : Number((completedCount / orderTotalCount).toFixed(4))
    return {
      senderCount: state.users.filter((user) => user.role === 'SENDER').length,
      riderApprovedCount: state.users.filter(
        (user) => user.role === 'RIDER' && user.riderStatus === 'APPROVED',
      ).length,
      riderPendingCount: state.users.filter(
        (user) => user.role === 'RIDER' && user.riderStatus === 'PENDING',
      ).length,
      orderTotalCount,
      orderStatusCounts,
      completionRate,
      totalTransactionAmount: state.orders
        .filter((order) => order.paymentStatus === 'PAID')
        .reduce((sum, order) => sum + order.totalAmount, 0),
    }
  }

  /** Mock 演示工具：由种子数据中已通过审核的骑手推进订单，不需要切换登录账号。 */
  function simulateRiderAction(orderId, action) {
    const rider = state.users.find(
      (user) =>
        user.role === 'RIDER' &&
        user.riderStatus === 'APPROVED' &&
        user.status === 'ACTIVE',
    )
    if (!rider) {
      throw new MockApiError(409, 'RIDER_NOT_APPROVED', '没有可用的已通过审核骑手')
    }
    const order = findOrderById(Number(orderId))
    if (action === 'grab') return grabOrderFor(rider, order)
    if (action === 'pickup') {
      requireRiderOwnership(rider, order)
      return pickupOrderFor(order)
    }
    if (action === 'deliver') {
      requireRiderOwnership(rider, order)
      return deliverOrderFor(order)
    }
    throw validation('不支持的模拟操作')
  }

  function route({ method, path, query, body, request }) {
    if (method === 'POST' && path === '/api/v1/auth/register') {
      return register({ body })
    }
    if (method === 'POST' && path === '/api/v1/auth/login') {
      return login({ body })
    }
    if (method === 'GET' && path === '/api/v1/auth/me') {
      return getMe({ request })
    }
    if (method === 'GET' && path === '/api/v1/districts') {
      return listDistricts()
    }
    if (method === 'GET' && path === '/api/v1/riders/me/earnings') {
      return getMyEarnings({ request })
    }
    if (method === 'GET' && path === '/api/v1/admin/users') {
      return adminListUsers({ request, query })
    }
    if (method === 'GET' && path === '/api/v1/admin/orders') {
      return adminListOrders({ request, query })
    }
    if (method === 'GET' && path === '/api/v1/admin/stats') {
      return adminGetStats({ request })
    }
    const adminUserStatusMatch =
      /^\/api\/v1\/admin\/users\/(\d+)\/status$/.exec(path)
    if (method === 'PATCH' && adminUserStatusMatch) {
      return adminUpdateUserStatus({
        request,
        body,
        id: Number(adminUserStatusMatch[1]),
      })
    }
    const adminReviewMatch =
      /^\/api\/v1\/admin\/riders\/(\d+)\/review$/.exec(path)
    if (method === 'PATCH' && adminReviewMatch) {
      return adminReviewRider({
        request,
        body,
        id: Number(adminReviewMatch[1]),
      })
    }
    const adminCancelMatch =
      /^\/api\/v1\/admin\/orders\/(\d+)\/cancel$/.exec(path)
    if (method === 'POST' && adminCancelMatch) {
      return adminCancelOrder({
        request,
        body,
        id: Number(adminCancelMatch[1]),
      })
    }
    if (method === 'POST' && path === '/api/v1/orders/quote') {
      return quoteOrder({ request, body })
    }
    if (method === 'POST' && path === '/api/v1/orders') {
      return createOrder({ request, body })
    }
    if (method === 'GET' && path === '/api/v1/orders') {
      return listOrders({ request, query })
    }
    if (method === 'GET' && path === '/api/v1/riders/hall') {
      return listHall({ request, query })
    }
    const actionMatch =
      /^\/api\/v1\/orders\/(\d+)\/(pay|cancel|confirm|grab|pickup|deliver)$/.exec(
        path,
      )
    if (method === 'POST' && actionMatch) {
      const id = Number(actionMatch[1])
      const action = actionMatch[2]
      if (action === 'pay') return payOrder({ request, id })
      if (action === 'cancel') return cancelOrder({ request, body, id })
      if (action === 'confirm') return confirmOrder({ request, id })
      if (action === 'grab') return grabOrder({ request, id })
      if (action === 'pickup') return pickupOrder({ request, id })
      if (action === 'deliver') return deliverOrder({ request, id })
    }
    const detailMatch = /^\/api\/v1\/orders\/(\d+)$/.exec(path)
    if (method === 'GET' && detailMatch) {
      return getOrder({ request, id: Number(detailMatch[1]) })
    }
    throw new MockApiError(404, 'NOT_FOUND', '接口不存在')
  }

  function handle(request = {}) {
    try {
      const method = String(request.method ?? 'GET').toUpperCase()
      const url = new URL(request.url ?? '/', 'http://mock.local')
      const path = url.pathname.replace(/\/+$/, '') || '/'
      const body = parseBody(request.body)
      const data = route({
        method,
        path,
        query: url.searchParams,
        body,
        request,
      })
      return {
        status: 200,
        body: { code: 'OK', message: 'success', data },
      }
    } catch (error) {
      if (error instanceof MockApiError) {
        return {
          status: error.status,
          body: { code: error.code, message: error.message, data: null },
        }
      }
      return {
        status: 500,
        body: { code: 'INTERNAL_ERROR', message: '服务器内部错误', data: null },
      }
    }
  }

  function reset() {
    state = createSeedState(currentNow())
    clearState(storage)
    saveState(storage, state)
  }

  return {
    handle,
    reset,
    simulateRiderAction,
  }
}
