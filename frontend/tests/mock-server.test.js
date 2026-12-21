import test from 'node:test'
import assert from 'node:assert/strict'

import { createMockServer } from '../src/mock/server.js'

function createTestServer(options = {}) {
  const server = createMockServer(options)
  const request = (method, url, { token, body, headers = {} } = {}) =>
    server.handle({
      method,
      url,
      headers: {
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...headers,
      },
      body,
    })
  return { server, request }
}

function createMemoryStorage() {
  const data = new Map()
  return {
    getItem: (key) => (data.has(key) ? data.get(key) : null),
    setItem: (key, value) => data.set(key, String(value)),
    removeItem: (key) => data.delete(key),
  }
}

const senderRegistration = {
  phone: '13800000005',
  password: '123456',
  nickname: '新用户',
  role: 'SENDER',
  senderType: 'INDIVIDUAL',
}

test('注册寄件人后自动登录，并可通过 /auth/me 恢复当前用户', async () => {
  const { request } = createTestServer()

  const registered = await request('POST', '/api/v1/auth/register', {
    body: senderRegistration,
  })
  assert.equal(registered.status, 200)
  assert.equal(registered.body.code, 'OK')
  assert.equal(registered.body.message, 'success')
  assert.equal(typeof registered.body.data.token, 'string')
  assert.equal(registered.body.data.user.phone, '13800000005')
  assert.equal(registered.body.data.user.role, 'SENDER')
  assert.equal(registered.body.data.user.senderType, 'INDIVIDUAL')
  assert.equal(registered.body.data.user.riderStatus, null)
  assert.equal(registered.body.data.user.status, 'ACTIVE')
  assert.equal('password' in registered.body.data.user, false)

  const me = await request('GET', '/api/v1/auth/me', {
    token: registered.body.data.token,
  })
  assert.equal(me.status, 200)
  assert.equal(me.body.data.id, registered.body.data.user.id)
  assert.equal(me.body.data.nickname, '新用户')
})

test('注册骑手进入待审核状态，且注册参数按契约校验', async () => {
  const { request } = createTestServer()

  const rider = await request('POST', '/api/v1/auth/register', {
    body: {
      phone: '13800000006',
      password: '123456',
      nickname: '新骑手',
      role: 'RIDER',
    },
  })
  assert.equal(rider.status, 200)
  assert.equal(rider.body.data.user.riderStatus, 'PENDING')
  assert.equal(rider.body.data.user.senderType, null)

  const riderWithSenderType = await request('POST', '/api/v1/auth/register', {
    body: {
      phone: '13800000007',
      password: '123456',
      nickname: '新骑手',
      role: 'RIDER',
      senderType: 'INDIVIDUAL',
    },
  })
  assert.equal(riderWithSenderType.status, 400)
  assert.equal(riderWithSenderType.body.code, 'VALIDATION_ERROR')
  assert.equal(riderWithSenderType.body.data, null)

  const riderWithNullSenderType = await request('POST', '/api/v1/auth/register', {
    body: {
      phone: '13800000009',
      password: '123456',
      nickname: '新骑手',
      role: 'RIDER',
      senderType: null,
    },
  })
  assert.equal(riderWithNullSenderType.status, 400)
  assert.equal(riderWithNullSenderType.body.code, 'VALIDATION_ERROR')

  const admin = await request('POST', '/api/v1/auth/register', {
    body: {
      phone: '13800000008',
      password: '123456',
      nickname: '管理员',
      role: 'ADMIN',
    },
  })
  assert.equal(admin.status, 400)
  assert.equal(admin.body.code, 'VALIDATION_ERROR')

  const duplicate = await request('POST', '/api/v1/auth/register', {
    body: { ...senderRegistration, phone: '13800000001' },
  })
  assert.equal(duplicate.status, 409)
  assert.equal(duplicate.body.code, 'PHONE_ALREADY_REGISTERED')
})

test('登录成功返回 token，凭证错误统一返回 INVALID_CREDENTIALS', async () => {
  const { request } = createTestServer()

  const login = await request('POST', '/api/v1/auth/login', {
    body: { phone: '13800000001', password: '123456' },
  })
  assert.equal(login.status, 200)
  assert.equal(typeof login.body.data.token, 'string')
  assert.equal(login.body.data.user.nickname, '张三')
  assert.equal(login.body.data.user.role, 'SENDER')

  const wrongPassword = await request('POST', '/api/v1/auth/login', {
    body: { phone: '13800000001', password: 'wrong-password' },
  })
  assert.equal(wrongPassword.status, 401)
  assert.equal(wrongPassword.body.code, 'INVALID_CREDENTIALS')
  assert.equal(wrongPassword.body.data, null)

  const unknownPhone = await request('POST', '/api/v1/auth/login', {
    body: { phone: '13999999999', password: '123456' },
  })
  assert.equal(unknownPhone.status, 401)
  assert.equal(unknownPhone.body.code, 'INVALID_CREDENTIALS')

  const badFormat = await request('POST', '/api/v1/auth/login', {
    body: { phone: '12345', password: '123456' },
  })
  assert.equal(badFormat.status, 400)
  assert.equal(badFormat.body.code, 'VALIDATION_ERROR')

  const pendingRider = await request('POST', '/api/v1/auth/login', {
    body: { phone: '13800000004', password: '123456' },
  })
  assert.equal(pendingRider.status, 200)
  assert.equal(pendingRider.body.data.user.riderStatus, 'PENDING')
})

test('缺少 token 或 token 过期时返回 UNAUTHORIZED', async () => {
  let current = new Date('2026-01-01T00:00:00Z')
  const { request } = createTestServer({ now: () => current })

  const noToken = await request('GET', '/api/v1/auth/me')
  assert.equal(noToken.status, 401)
  assert.equal(noToken.body.code, 'UNAUTHORIZED')
  assert.equal(noToken.body.data, null)

  const login = await request('POST', '/api/v1/auth/login', {
    body: { phone: '13800000001', password: '123456' },
  })
  const token = login.body.data.token

  current = new Date(current.getTime() + 23 * 60 * 60 * 1000)
  const stillValid = await request('GET', '/api/v1/auth/me', { token })
  assert.equal(stillValid.status, 200)

  current = new Date(current.getTime() + 2 * 60 * 60 * 1000)
  const expired = await request('GET', '/api/v1/auth/me', { token })
  assert.equal(expired.status, 401)
  assert.equal(expired.body.code, 'UNAUTHORIZED')
})

test('Mock 数据持久化后，新建服务实例仍能恢复登录态', async () => {
  const storage = createMemoryStorage()
  const first = createTestServer({ storage })

  const registered = await first.request('POST', '/api/v1/auth/register', {
    body: senderRegistration,
  })
  const token = registered.body.data.token

  const second = createTestServer({ storage })
  const me = await second.request('GET', '/api/v1/auth/me', { token })
  assert.equal(me.status, 200)
  assert.equal(me.body.data.phone, senderRegistration.phone)

  const login = await second.request('POST', '/api/v1/auth/login', {
    body: { phone: senderRegistration.phone, password: senderRegistration.password },
  })
  assert.equal(login.status, 200)
  assert.equal(login.body.data.user.nickname, senderRegistration.nickname)
})

test('Mock 持久化数据不包含明文密码字段', async () => {
  const storage = createMemoryStorage()
  const { request } = createTestServer({ storage })

  const registered = await request('POST', '/api/v1/auth/register', {
    body: senderRegistration,
  })
  assert.equal(registered.status, 200)

  const raw = storage.getItem('sudee_mock_db')
  assert.ok(raw)
  assert.equal(raw.includes('"password":'), false)
  assert.equal(raw.includes(senderRegistration.password), false)
  assert.equal(raw.includes('"passwordHash":'), true)
})

test('区域列表为公开接口并返回 8 个预置区域', async () => {
  const { request } = createTestServer()
  const response = await request('GET', '/api/v1/districts')
  assert.equal(response.status, 200)
  assert.equal(response.body.code, 'OK')
  assert.equal(response.body.data.length, 8)
  assert.deepEqual(response.body.data[0], { id: 1, name: '中心区' })
  assert.deepEqual(response.body.data[7], { id: 8, name: '空港区' })
})

async function loginAs(request, phone, password = '123456') {
  const response = await request('POST', '/api/v1/auth/login', {
    body: { phone, password },
  })
  assert.equal(response.status, 200, `登录 ${phone} 应成功`)
  return response.body.data.token
}

const orderPayload = {
  pickupDistrictId: 1,
  pickupAddress: '中心区人民路 88 号',
  pickupContact: '张三',
  pickupPhone: '13800000001',
  deliveryDistrictId: 2,
  deliveryAddress: '东城区建设街 12 号',
  receiverName: '李四',
  receiverPhone: '13900000001',
  itemCategory: 'DOCUMENT',
  itemDescription: '合同文件一份',
  weightKg: 1.2,
  note: '请轻拿轻放',
}

function createOrder(request, token, overrides = {}) {
  return request('POST', '/api/v1/orders', {
    token,
    body: { ...orderPayload, ...overrides },
  })
}

async function createPaidOrder(request, token, overrides = {}) {
  const created = await createOrder(request, token, overrides)
  assert.equal(created.status, 200)
  const paid = await request('POST', `/api/v1/orders/${created.body.data.id}/pay`, {
    token,
  })
  assert.equal(paid.status, 200)
  return paid.body.data
}

test('询价只返回计价结果，按角色与区域校验', async () => {
  const { request } = createTestServer()
  const sender = await loginAs(request, '13800000001')
  const rider = await loginAs(request, '13800000003')

  const quote = await request('POST', '/api/v1/orders/quote', {
    token: sender,
    body: { pickupDistrictId: 1, deliveryDistrictId: 2, weightKg: 6.5 },
  })
  assert.equal(quote.status, 200)
  assert.deepEqual(quote.body.data, {
    distanceKm: 7,
    distanceFee: 1400,
    weightFee: 200,
    totalAmount: 1600,
  })

  const anonymous = await request('POST', '/api/v1/orders/quote', {
    body: { pickupDistrictId: 1, deliveryDistrictId: 2, weightKg: 6.5 },
  })
  assert.equal(anonymous.status, 401)
  assert.equal(anonymous.body.code, 'UNAUTHORIZED')

  const riderQuote = await request('POST', '/api/v1/orders/quote', {
    token: rider,
    body: { pickupDistrictId: 1, deliveryDistrictId: 2, weightKg: 6.5 },
  })
  assert.equal(riderQuote.status, 403)
  assert.equal(riderQuote.body.code, 'FORBIDDEN')

  const missingDistrict = await request('POST', '/api/v1/orders/quote', {
    token: sender,
    body: { pickupDistrictId: 99, deliveryDistrictId: 2, weightKg: 6.5 },
  })
  assert.equal(missingDistrict.status, 404)
  assert.equal(missingDistrict.body.code, 'DISTRICT_NOT_FOUND')

  const tooHeavy = await request('POST', '/api/v1/orders/quote', {
    token: sender,
    body: { pickupDistrictId: 1, deliveryDistrictId: 2, weightKg: 50.01 },
  })
  assert.equal(tooHeavy.status, 400)
  assert.equal(tooHeavy.body.code, 'VALIDATION_ERROR')

  const tooPrecise = await request('POST', '/api/v1/orders/quote', {
    token: sender,
    body: { pickupDistrictId: 1, deliveryDistrictId: 2, weightKg: 6.555 },
  })
  assert.equal(tooPrecise.status, 400)
  assert.equal(tooPrecise.body.code, 'VALIDATION_ERROR')
})

test('创建订单由服务端重新计算报价并忽略客户端金额', async () => {
  const { request } = createTestServer()
  const sender = await loginAs(request, '13800000001')

  const created = await createOrder(request, sender, {
    weightKg: 6.5,
    totalAmount: 1,
    distanceFee: 1,
    weightFee: 1,
  })
  assert.equal(created.status, 200)
  const order = created.body.data
  assert.equal(order.status, 'PENDING_PAYMENT')
  assert.equal(order.paymentStatus, 'UNPAID')
  assert.equal(order.senderId, 2)
  assert.equal(order.senderNickname, '张三')
  assert.equal(order.senderPhone, '13800000001')
  assert.equal(order.riderId, null)
  assert.equal(order.riderNickname, null)
  assert.equal(order.pickupDistrict.id, 1)
  assert.equal(order.pickupDistrict.name, '中心区')
  assert.equal(order.deliveryDistrict.id, 2)
  assert.equal(order.deliveryDistrict.name, '东城区')
  assert.equal(order.distanceKm, 7)
  assert.equal(order.distanceFee, 1400)
  assert.equal(order.weightFee, 200)
  assert.equal(order.totalAmount, 1600)
  assert.equal(order.note, '请轻拿轻放')
  assert.equal(order.expectedPickupTime, null)
  assert.equal(order.paidAt, null)
  assert.equal(order.acceptedAt, null)
  assert.equal(order.completedAt, null)
  assert.equal(order.cancelledAt, null)
  assert.match(order.createdAt, /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/)

  const rider = await loginAs(request, '13800000003')
  const riderCreate = await createOrder(request, rider)
  assert.equal(riderCreate.status, 403)
  assert.equal(riderCreate.body.code, 'FORBIDDEN')
})

test('创建订单校验必填项、电话、重量与预约取件时间', async () => {
  const { request } = createTestServer()
  const sender = await loginAs(request, '13800000001')

  const missingAddress = await createOrder(request, sender, { pickupAddress: '' })
  assert.equal(missingAddress.status, 400)
  assert.equal(missingAddress.body.code, 'VALIDATION_ERROR')

  const badPhone = await createOrder(request, sender, { receiverPhone: '12345' })
  assert.equal(badPhone.status, 400)
  assert.equal(badPhone.body.code, 'VALIDATION_ERROR')

  const badCategory = await createOrder(request, sender, { itemCategory: 'UNKNOWN' })
  assert.equal(badCategory.status, 400)
  assert.equal(badCategory.body.code, 'VALIDATION_ERROR')

  const pastTime = await createOrder(request, sender, {
    expectedPickupTime: '2000-01-01 00:00:00',
  })
  assert.equal(pastTime.status, 400)
  assert.equal(pastTime.body.code, 'VALIDATION_ERROR')

  const badTime = await createOrder(request, sender, {
    expectedPickupTime: '2026/01/01 12:00',
  })
  assert.equal(badTime.status, 400)
  assert.equal(badTime.body.code, 'VALIDATION_ERROR')

  const missingDistrict = await createOrder(request, sender, {
    deliveryDistrictId: 99,
  })
  assert.equal(missingDistrict.status, 404)
  assert.equal(missingDistrict.body.code, 'DISTRICT_NOT_FOUND')

  const future = await createOrder(request, sender, {
    expectedPickupTime: '2099-01-01 12:30:00',
  })
  assert.equal(future.status, 200)
  assert.equal(future.body.data.expectedPickupTime, '2099-01-01 12:30:00')
})

test('订单列表按角色返回本人订单并支持状态过滤与分页', async () => {
  const { request } = createTestServer()
  const sender = await loginAs(request, '13800000001')
  const otherSender = await loginAs(request, '13800000002')

  const first = await createOrder(request, sender)
  const second = await createOrder(request, sender)
  await createOrder(request, otherSender)
  const paid = await request('POST', `/api/v1/orders/${first.body.data.id}/pay`, {
    token: sender,
  })
  assert.equal(paid.status, 200)

  const list = await request('GET', '/api/v1/orders', { token: sender })
  assert.equal(list.status, 200)
  assert.equal(list.body.data.total, 2)
  assert.equal(list.body.data.page, 1)
  assert.equal(list.body.data.size, 10)
  assert.deepEqual(
    list.body.data.items.map((order) => order.id),
    [second.body.data.id, first.body.data.id],
  )

  const filtered = await request(
    'GET',
    '/api/v1/orders?status=WAITING_RIDER',
    { token: sender },
  )
  assert.equal(filtered.body.data.total, 1)
  assert.equal(filtered.body.data.items[0].id, first.body.data.id)

  const paged = await request('GET', '/api/v1/orders?page=2&size=1', {
    token: sender,
  })
  assert.equal(paged.body.data.total, 2)
  assert.equal(paged.body.data.items.length, 1)
  assert.equal(paged.body.data.items[0].id, first.body.data.id)

  const badStatus = await request('GET', '/api/v1/orders?status=UNKNOWN', {
    token: sender,
  })
  assert.equal(badStatus.status, 400)
  assert.equal(badStatus.body.code, 'VALIDATION_ERROR')

  const badSize = await request('GET', '/api/v1/orders?size=51', { token: sender })
  assert.equal(badSize.status, 400)
  assert.equal(badSize.body.code, 'VALIDATION_ERROR')

  const admin = await loginAs(request, '13800000000')
  const adminList = await request('GET', '/api/v1/orders', { token: admin })
  assert.equal(adminList.status, 403)
  assert.equal(adminList.body.code, 'FORBIDDEN')
})

test('订单详情仅寄件人本人、接单骑手与管理员可见', async () => {
  const { request } = createTestServer()
  const sender = await loginAs(request, '13800000001')
  const otherSender = await loginAs(request, '13800000002')
  const rider = await loginAs(request, '13800000003')
  const admin = await loginAs(request, '13800000000')

  const created = await createOrder(request, sender)
  const orderId = created.body.data.id

  const owner = await request('GET', `/api/v1/orders/${orderId}`, { token: sender })
  assert.equal(owner.status, 200)
  assert.equal(owner.body.data.id, orderId)

  const other = await request('GET', `/api/v1/orders/${orderId}`, {
    token: otherSender,
  })
  assert.equal(other.status, 403)
  assert.equal(other.body.code, 'FORBIDDEN')

  const riderBeforeGrab = await request('GET', `/api/v1/orders/${orderId}`, {
    token: rider,
  })
  assert.equal(riderBeforeGrab.status, 403)
  assert.equal(riderBeforeGrab.body.code, 'FORBIDDEN')

  const adminDetail = await request('GET', `/api/v1/orders/${orderId}`, {
    token: admin,
  })
  assert.equal(adminDetail.status, 200)

  const missing = await request('GET', '/api/v1/orders/99999', { token: sender })
  assert.equal(missing.status, 404)
  assert.equal(missing.body.code, 'ORDER_NOT_FOUND')

  const anonymous = await request('GET', `/api/v1/orders/${orderId}`)
  assert.equal(anonymous.status, 401)
  assert.equal(anonymous.body.code, 'UNAUTHORIZED')
})

test('支付使订单进入待接单且幂等，取消已支付订单会退款', async () => {
  const { request } = createTestServer()
  const sender = await loginAs(request, '13800000001')
  const otherSender = await loginAs(request, '13800000002')

  const created = await createOrder(request, sender)
  const orderId = created.body.data.id

  const paid = await request('POST', `/api/v1/orders/${orderId}/pay`, {
    token: sender,
  })
  assert.equal(paid.status, 200)
  assert.equal(paid.body.data.status, 'WAITING_RIDER')
  assert.equal(paid.body.data.paymentStatus, 'PAID')
  assert.notEqual(paid.body.data.paidAt, null)

  const paidAgain = await request('POST', `/api/v1/orders/${orderId}/pay`, {
    token: sender,
  })
  assert.equal(paidAgain.status, 200)
  assert.equal(paidAgain.body.data.paidAt, paid.body.data.paidAt)

  const otherPay = await request('POST', `/api/v1/orders/${orderId}/pay`, {
    token: otherSender,
  })
  assert.equal(otherPay.status, 403)
  assert.equal(otherPay.body.code, 'FORBIDDEN')

  const cancelled = await request('POST', `/api/v1/orders/${orderId}/cancel`, {
    token: sender,
    body: { reason: '不需要了' },
  })
  assert.equal(cancelled.status, 200)
  assert.equal(cancelled.body.data.status, 'CANCELLED')
  assert.equal(cancelled.body.data.paymentStatus, 'REFUNDED')
  assert.notEqual(cancelled.body.data.refundedAt, null)
  assert.equal(cancelled.body.data.cancelledBy, 2)
  assert.equal(cancelled.body.data.cancelReason, '不需要了')
  assert.notEqual(cancelled.body.data.cancelledAt, null)

  const payAfterCancel = await request('POST', `/api/v1/orders/${orderId}/pay`, {
    token: sender,
  })
  assert.equal(payAfterCancel.status, 409)
  assert.equal(payAfterCancel.body.code, 'ORDER_STATE_CONFLICT')

  const cancelAgain = await request('POST', `/api/v1/orders/${orderId}/cancel`, {
    token: sender,
  })
  assert.equal(cancelAgain.status, 409)
  assert.equal(cancelAgain.body.code, 'ORDER_STATE_CONFLICT')
})

test('未支付订单取消后保持未支付，已支付订单不能重复签收', async () => {
  const { request } = createTestServer()
  const sender = await loginAs(request, '13800000001')

  const created = await createOrder(request, sender)
  const orderId = created.body.data.id

  const cancelled = await request('POST', `/api/v1/orders/${orderId}/cancel`, {
    token: sender,
  })
  assert.equal(cancelled.status, 200)
  assert.equal(cancelled.body.data.status, 'CANCELLED')
  assert.equal(cancelled.body.data.paymentStatus, 'UNPAID')
  assert.equal(cancelled.body.data.refundedAt, null)
  assert.equal(cancelled.body.data.cancelReason, null)

  const orderForLongReason = await createOrder(request, sender)
  const tooLongReason = await request(
    'POST',
    `/api/v1/orders/${orderForLongReason.body.data.id}/cancel`,
    {
    token: sender,
    body: { reason: 'x'.repeat(201) },
    },
  )
  assert.equal(tooLongReason.status, 400)
  assert.equal(tooLongReason.body.code, 'VALIDATION_ERROR')

  const paidOrder = await createPaidOrder(request, sender)
  const confirmEarly = await request(
    'POST',
    `/api/v1/orders/${paidOrder.id}/confirm`,
    { token: sender },
  )
  assert.equal(confirmEarly.status, 409)
  assert.equal(confirmEarly.body.code, 'ORDER_STATE_CONFLICT')
})

test('订单大厅只对审核通过的骑手开放且不泄露隐私字段', async () => {
  const { request } = createTestServer()
  const sender = await loginAs(request, '13800000001')
  const approvedRider = await loginAs(request, '13800000003')
  const pendingRider = await loginAs(request, '13800000004')

  const waiting = await createPaidOrder(request, sender, {
    weightKg: 6.5,
    note: '请轻拿轻放',
  })
  await createOrder(request, sender)

  const pendingHall = await request('GET', '/api/v1/riders/hall', {
    token: pendingRider,
  })
  assert.equal(pendingHall.status, 403)
  assert.equal(pendingHall.body.code, 'RIDER_NOT_APPROVED')

  const senderHall = await request('GET', '/api/v1/riders/hall', {
    token: sender,
  })
  assert.equal(senderHall.status, 403)
  assert.equal(senderHall.body.code, 'FORBIDDEN')

  const hall = await request('GET', '/api/v1/riders/hall', {
    token: approvedRider,
  })
  assert.equal(hall.status, 200)
  assert.equal(hall.body.data.total, 1)
  const item = hall.body.data.items[0]
  assert.equal(item.id, waiting.id)
  assert.equal(item.status, 'WAITING_RIDER')
  assert.equal(item.pickupDistrict.name, '中心区')
  assert.equal(item.deliveryDistrict.name, '东城区')
  assert.equal(item.totalAmount, 1600)
  assert.equal(item.weightKg, 6.5)
  assert.equal(item.itemCategory, 'DOCUMENT')
  assert.equal('pickupAddress' in item, false)
  assert.equal('pickupContact' in item, false)
  assert.equal('pickupPhone' in item, false)
  assert.equal('deliveryAddress' in item, false)
  assert.equal('receiverName' in item, false)
  assert.equal('receiverPhone' in item, false)
  assert.equal('note' in item, false)
})

test('骑手抢单、取件、送达与寄件人签收完成订单闭环', async () => {
  const { request } = createTestServer()
  const sender = await loginAs(request, '13800000001')
  const rider = await loginAs(request, '13800000003')
  const pendingRider = await loginAs(request, '13800000004')

  const waiting = await createPaidOrder(request, sender)
  const orderId = waiting.id

  const pendingGrab = await request('POST', `/api/v1/orders/${orderId}/grab`, {
    token: pendingRider,
  })
  assert.equal(pendingGrab.status, 403)
  assert.equal(pendingGrab.body.code, 'RIDER_NOT_APPROVED')

  const senderGrab = await request('POST', `/api/v1/orders/${orderId}/grab`, {
    token: sender,
  })
  assert.equal(senderGrab.status, 403)
  assert.equal(senderGrab.body.code, 'FORBIDDEN')

  const pickupBeforeGrab = await request(
    'POST',
    `/api/v1/orders/${orderId}/pickup`,
    { token: rider },
  )
  assert.equal(pickupBeforeGrab.status, 403)
  assert.equal(pickupBeforeGrab.body.code, 'FORBIDDEN')

  const grabbed = await request('POST', `/api/v1/orders/${orderId}/grab`, {
    token: rider,
  })
  assert.equal(grabbed.status, 200)
  assert.equal(grabbed.body.data.status, 'ACCEPTED')
  assert.equal(grabbed.body.data.riderId, 4)
  assert.equal(grabbed.body.data.riderNickname, '骑手小王')
  assert.equal(grabbed.body.data.riderPhone, '13800000003')
  assert.notEqual(grabbed.body.data.acceptedAt, null)

  const grabAgain = await request('POST', `/api/v1/orders/${orderId}/grab`, {
    token: rider,
  })
  assert.equal(grabAgain.status, 409)
  assert.equal(grabAgain.body.code, 'ORDER_ALREADY_TAKEN')

  const hallAfterGrab = await request('GET', '/api/v1/riders/hall', {
    token: rider,
  })
  assert.equal(hallAfterGrab.body.data.total, 0)

  const riderDetail = await request('GET', `/api/v1/orders/${orderId}`, {
    token: rider,
  })
  assert.equal(riderDetail.status, 200)
  assert.equal(riderDetail.body.data.pickupAddress, orderPayload.pickupAddress)

  const senderCancelAfterGrab = await request(
    'POST',
    `/api/v1/orders/${orderId}/cancel`,
    { token: sender },
  )
  assert.equal(senderCancelAfterGrab.status, 409)
  assert.equal(senderCancelAfterGrab.body.code, 'ORDER_STATE_CONFLICT')

  const pickedUp = await request('POST', `/api/v1/orders/${orderId}/pickup`, {
    token: rider,
  })
  assert.equal(pickedUp.status, 200)
  assert.equal(pickedUp.body.data.status, 'PICKED_UP')
  assert.notEqual(pickedUp.body.data.pickedUpAt, null)

  const pickupAgain = await request('POST', `/api/v1/orders/${orderId}/pickup`, {
    token: rider,
  })
  assert.equal(pickupAgain.status, 409)
  assert.equal(pickupAgain.body.code, 'ORDER_STATE_CONFLICT')

  const delivered = await request('POST', `/api/v1/orders/${orderId}/deliver`, {
    token: rider,
  })
  assert.equal(delivered.status, 200)
  assert.equal(delivered.body.data.status, 'DELIVERED')
  assert.notEqual(delivered.body.data.deliveredAt, null)

  const completed = await request(
    'POST',
    `/api/v1/orders/${orderId}/confirm`,
    { token: sender },
  )
  assert.equal(completed.status, 200)
  assert.equal(completed.body.data.status, 'COMPLETED')
  assert.notEqual(completed.body.data.completedAt, null)

  const confirmAgain = await request(
    'POST',
    `/api/v1/orders/${orderId}/confirm`,
    { token: sender },
  )
  assert.equal(confirmAgain.status, 409)
  assert.equal(confirmAgain.body.code, 'ORDER_STATE_CONFLICT')

  const riderOrders = await request('GET', '/api/v1/orders', { token: rider })
  assert.equal(riderOrders.status, 200)
  assert.equal(riderOrders.body.data.total, 1)
  assert.equal(riderOrders.body.data.items[0].id, orderId)
  assert.equal(riderOrders.body.data.items[0].status, 'COMPLETED')
})

test('Mock 演示可用模拟骑手操作推进订单，且持久化后订单仍可读取', async () => {
  const storage = createMemoryStorage()
  const first = createTestServer({ storage })
  const sender = await loginAs(first.request, '13800000001')
  const waiting = await createPaidOrder(first.request, sender)

  const grabbed = await first.server.simulateRiderAction(waiting.id, 'grab')
  assert.equal(grabbed.status, 'ACCEPTED')
  assert.equal(grabbed.riderId, 4)

  const pickedUp = await first.server.simulateRiderAction(waiting.id, 'pickup')
  assert.equal(pickedUp.status, 'PICKED_UP')

  const delivered = await first.server.simulateRiderAction(waiting.id, 'deliver')
  assert.equal(delivered.status, 'DELIVERED')

  const second = createTestServer({ storage })
  const restored = await second.request('GET', `/api/v1/orders/${waiting.id}`, {
    token: sender,
  })
  assert.equal(restored.status, 200)
  assert.equal(restored.body.data.status, 'DELIVERED')

  const completed = await second.request(
    'POST',
    `/api/v1/orders/${waiting.id}/confirm`,
    { token: sender },
  )
  assert.equal(completed.status, 200)
  assert.equal(completed.body.data.status, 'COMPLETED')

  await assert.rejects(
    async () => first.server.simulateRiderAction(waiting.id, 'pickup'),
    (error) => error.code === 'ORDER_STATE_CONFLICT',
  )
})
