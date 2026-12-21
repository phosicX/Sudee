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
  const paid = await request(
    'POST',
    `/api/v1/orders/${created.body.data.id}/pay`,
    { token },
  )
  assert.equal(paid.status, 200)
  return paid.body.data
}

async function runRiderActions(request, token, orderId, actions) {
  for (const action of actions) {
    const response = await request(
      'POST',
      `/api/v1/orders/${orderId}/${action}`,
      { token },
    )
    assert.equal(response.status, 200, `${action} 应成功`)
  }
}

test('骑手收益只统计本人已完成订单，未通过审核的骑手为 0', async () => {
  const { request } = createTestServer()
  const sender = await loginAs(request, '13800000001')
  const rider = await loginAs(request, '13800000003')
  const pendingRider = await loginAs(request, '13800000004')

  const initial = await request('GET', '/api/v1/riders/me/earnings', {
    token: rider,
  })
  assert.equal(initial.status, 200)
  assert.deepEqual(initial.body.data, {
    completedOrderCount: 0,
    totalEarnings: 0,
  })

  const pending = await request('GET', '/api/v1/riders/me/earnings', {
    token: pendingRider,
  })
  assert.equal(pending.status, 200)
  assert.deepEqual(pending.body.data, {
    completedOrderCount: 0,
    totalEarnings: 0,
  })

  const senderRequest = await request('GET', '/api/v1/riders/me/earnings', {
    token: sender,
  })
  assert.equal(senderRequest.status, 403)
  assert.equal(senderRequest.body.code, 'FORBIDDEN')

  const anonymous = await request('GET', '/api/v1/riders/me/earnings')
  assert.equal(anonymous.status, 401)
  assert.equal(anonymous.body.code, 'UNAUTHORIZED')

  const first = await createPaidOrder(request, sender, { weightKg: 1.2 })
  const second = await createPaidOrder(request, sender, { weightKg: 6.5 })

  await runRiderActions(request, rider, first.id, ['grab', 'pickup', 'deliver'])
  const firstConfirmed = await request(
    'POST',
    `/api/v1/orders/${first.id}/confirm`,
    { token: sender },
  )
  assert.equal(firstConfirmed.status, 200)

  await runRiderActions(request, rider, second.id, [
    'grab',
    'pickup',
    'deliver',
  ])
  const afterOne = await request('GET', '/api/v1/riders/me/earnings', {
    token: rider,
  })
  assert.deepEqual(afterOne.body.data, {
    completedOrderCount: 1,
    totalEarnings: 1400,
  })

  const secondConfirmed = await request(
    'POST',
    `/api/v1/orders/${second.id}/confirm`,
    { token: sender },
  )
  assert.equal(secondConfirmed.status, 200)
  const afterTwo = await request('GET', '/api/v1/riders/me/earnings', {
    token: rider,
  })
  assert.deepEqual(afterTwo.body.data, {
    completedOrderCount: 2,
    totalEarnings: 3000,
  })
})

test('管理员用户列表支持角色、状态、审核状态、关键词筛选与分页', async () => {
  const { request } = createTestServer()
  const admin = await loginAs(request, '13800000000')
  const sender = await loginAs(request, '13800000001')
  const rider = await loginAs(request, '13800000003')

  const all = await request('GET', '/api/v1/admin/users', { token: admin })
  assert.equal(all.status, 200)
  assert.equal(all.body.data.total, 5)
  assert.equal(all.body.data.page, 1)
  assert.equal(all.body.data.size, 10)
  assert.equal(all.body.data.items.length, 5)
  for (const user of all.body.data.items) {
    assert.equal('password' in user, false)
    assert.equal('passwordHash' in user, false)
  }

  const riders = await request('GET', '/api/v1/admin/users?role=RIDER', {
    token: admin,
  })
  assert.equal(riders.body.data.total, 2)

  const pending = await request(
    'GET',
    '/api/v1/admin/users?riderStatus=PENDING',
    { token: admin },
  )
  assert.equal(pending.body.data.total, 1)
  assert.equal(pending.body.data.items[0].phone, '13800000004')

  const active = await request('GET', '/api/v1/admin/users?status=ACTIVE', {
    token: admin,
  })
  assert.equal(active.body.data.total, 5)

  const keyword = await request('GET', '/api/v1/admin/users?keyword=张三', {
    token: admin,
  })
  assert.equal(keyword.body.data.total, 1)
  assert.equal(keyword.body.data.items[0].phone, '13800000001')

  const keywordPhone = await request(
    'GET',
    '/api/v1/admin/users?keyword=0004',
    { token: admin },
  )
  assert.equal(keywordPhone.body.data.total, 1)
  assert.equal(keywordPhone.body.data.items[0].phone, '13800000004')

  const paged = await request('GET', '/api/v1/admin/users?page=2&size=2', {
    token: admin,
  })
  assert.equal(paged.body.data.total, 5)
  assert.equal(paged.body.data.items.length, 2)
  assert.equal(paged.body.data.page, 2)
  assert.equal(paged.body.data.size, 2)

  const badRole = await request('GET', '/api/v1/admin/users?role=UNKNOWN', {
    token: admin,
  })
  assert.equal(badRole.status, 400)
  assert.equal(badRole.body.code, 'VALIDATION_ERROR')

  const badStatus = await request('GET', '/api/v1/admin/users?status=UNKNOWN', {
    token: admin,
  })
  assert.equal(badStatus.status, 400)
  assert.equal(badStatus.body.code, 'VALIDATION_ERROR')

  const badRiderStatus = await request(
    'GET',
    '/api/v1/admin/users?riderStatus=UNKNOWN',
    { token: admin },
  )
  assert.equal(badRiderStatus.status, 400)
  assert.equal(badRiderStatus.body.code, 'VALIDATION_ERROR')

  const longKeyword = await request(
    'GET',
    `/api/v1/admin/users?keyword=${'x'.repeat(51)}`,
    { token: admin },
  )
  assert.equal(longKeyword.status, 400)
  assert.equal(longKeyword.body.code, 'VALIDATION_ERROR')

  const forbiddenSender = await request('GET', '/api/v1/admin/users', {
    token: sender,
  })
  assert.equal(forbiddenSender.status, 403)
  assert.equal(forbiddenSender.body.code, 'FORBIDDEN')

  const forbiddenRider = await request('GET', '/api/v1/admin/users', {
    token: rider,
  })
  assert.equal(forbiddenRider.status, 403)
  assert.equal(forbiddenRider.body.code, 'FORBIDDEN')

  const anonymous = await request('GET', '/api/v1/admin/users')
  assert.equal(anonymous.status, 401)
  assert.equal(anonymous.body.code, 'UNAUTHORIZED')
})

test('管理员启用与禁用账号，禁用后旧 token 与登录均被拒绝', async () => {
  const { request } = createTestServer()
  const admin = await loginAs(request, '13800000000')
  const sender = await loginAs(request, '13800000001')

  const created = await createOrder(request, sender)
  assert.equal(created.status, 200)

  const disabled = await request('PATCH', '/api/v1/admin/users/2/status', {
    token: admin,
    body: { status: 'DISABLED' },
  })
  assert.equal(disabled.status, 200)
  assert.equal(disabled.body.data.status, 'DISABLED')

  const me = await request('GET', '/api/v1/auth/me', { token: sender })
  assert.equal(me.status, 403)
  assert.equal(me.body.code, 'ACCOUNT_DISABLED')

  const login = await request('POST', '/api/v1/auth/login', {
    body: { phone: '13800000001', password: '123456' },
  })
  assert.equal(login.status, 403)
  assert.equal(login.body.code, 'ACCOUNT_DISABLED')

  const adminView = await request(
    'GET',
    `/api/v1/orders/${created.body.data.id}`,
    { token: admin },
  )
  assert.equal(adminView.status, 200)
  assert.equal(adminView.body.data.status, 'PENDING_PAYMENT')

  const enabled = await request('PATCH', '/api/v1/admin/users/2/status', {
    token: admin,
    body: { status: 'ACTIVE' },
  })
  assert.equal(enabled.status, 200)
  assert.equal(enabled.body.data.status, 'ACTIVE')

  const loginAgain = await request('POST', '/api/v1/auth/login', {
    body: { phone: '13800000001', password: '123456' },
  })
  assert.equal(loginAgain.status, 200)

  const cannotDisableAdmin = await request(
    'PATCH',
    '/api/v1/admin/users/1/status',
    { token: admin, body: { status: 'DISABLED' } },
  )
  assert.equal(cannotDisableAdmin.status, 409)
  assert.equal(cannotDisableAdmin.body.code, 'CANNOT_DISABLE_ADMIN')

  const invalidStatus = await request(
    'PATCH',
    '/api/v1/admin/users/2/status',
    { token: admin, body: { status: 'UNKNOWN' } },
  )
  assert.equal(invalidStatus.status, 400)
  assert.equal(invalidStatus.body.code, 'VALIDATION_ERROR')

  const missingUser = await request(
    'PATCH',
    '/api/v1/admin/users/999/status',
    { token: admin, body: { status: 'DISABLED' } },
  )
  assert.equal(missingUser.status, 404)
  assert.equal(missingUser.body.code, 'USER_NOT_FOUND')

  const forbidden = await request(
    'PATCH',
    '/api/v1/admin/users/2/status',
    { token: await loginAs(request, '13800000003'), body: { status: 'DISABLED' } },
  )
  assert.equal(forbidden.status, 403)
  assert.equal(forbidden.body.code, 'FORBIDDEN')
})

test('管理员审核骑手，只有待审核骑手可以被审核', async () => {
  const { request } = createTestServer()
  const admin = await loginAs(request, '13800000000')
  const pendingRider = await loginAs(request, '13800000004')
  const sender = await loginAs(request, '13800000001')

  const before = await request('GET', '/api/v1/riders/hall', {
    token: pendingRider,
  })
  assert.equal(before.status, 403)
  assert.equal(before.body.code, 'RIDER_NOT_APPROVED')

  const approved = await request('PATCH', '/api/v1/admin/riders/5/review', {
    token: admin,
    body: { decision: 'APPROVED' },
  })
  assert.equal(approved.status, 200)
  assert.equal(approved.body.data.riderStatus, 'APPROVED')

  const after = await request('GET', '/api/v1/riders/hall', {
    token: pendingRider,
  })
  assert.equal(after.status, 200)

  const again = await request('PATCH', '/api/v1/admin/riders/5/review', {
    token: admin,
    body: { decision: 'REJECTED' },
  })
  assert.equal(again.status, 409)
  assert.equal(again.body.code, 'RIDER_NOT_PENDING')

  const notRider = await request('PATCH', '/api/v1/admin/riders/2/review', {
    token: admin,
    body: { decision: 'APPROVED' },
  })
  assert.equal(notRider.status, 409)
  assert.equal(notRider.body.code, 'RIDER_NOT_PENDING')

  const invalidDecision = await request(
    'PATCH',
    '/api/v1/admin/riders/4/review',
    { token: admin, body: { decision: 'UNKNOWN' } },
  )
  assert.equal(invalidDecision.status, 400)
  assert.equal(invalidDecision.body.code, 'VALIDATION_ERROR')

  const missing = await request('PATCH', '/api/v1/admin/riders/999/review', {
    token: admin,
    body: { decision: 'APPROVED' },
  })
  assert.equal(missing.status, 404)
  assert.equal(missing.body.code, 'USER_NOT_FOUND')

  const forbidden = await request('PATCH', '/api/v1/admin/riders/4/review', {
    token: sender,
    body: { decision: 'REJECTED' },
  })
  assert.equal(forbidden.status, 403)
  assert.equal(forbidden.body.code, 'FORBIDDEN')

  const registered = await request('POST', '/api/v1/auth/register', {
    body: {
      phone: '13800000006',
      password: '123456',
      nickname: '新骑手',
      role: 'RIDER',
    },
  })
  assert.equal(registered.status, 200)
  const newRiderId = registered.body.data.user.id
  const rejected = await request(
    'PATCH',
    `/api/v1/admin/riders/${newRiderId}/review`,
    { token: admin, body: { decision: 'REJECTED' } },
  )
  assert.equal(rejected.status, 200)
  assert.equal(rejected.body.data.riderStatus, 'REJECTED')
})

test('管理员订单列表与取消订单，取消必须填写原因并正确处理退款', async () => {
  const { request } = createTestServer()
  const admin = await loginAs(request, '13800000000')
  const sender = await loginAs(request, '13800000001')
  const rider = await loginAs(request, '13800000003')

  const unpaid = await createOrder(request, sender)
  const paid = await createPaidOrder(request, sender, { weightKg: 6.5 })
  const completed = await createPaidOrder(request, sender, { weightKg: 1.2 })
  await runRiderActions(request, rider, completed.id, [
    'grab',
    'pickup',
    'deliver',
  ])
  const completedConfirm = await request(
    'POST',
    `/api/v1/orders/${completed.id}/confirm`,
    { token: sender },
  )
  assert.equal(completedConfirm.status, 200)

  const all = await request('GET', '/api/v1/admin/orders', { token: admin })
  assert.equal(all.status, 200)
  assert.equal(all.body.data.total, 3)

  const filtered = await request(
    'GET',
    '/api/v1/admin/orders?status=COMPLETED',
    { token: admin },
  )
  assert.equal(filtered.body.data.total, 1)
  assert.equal(filtered.body.data.items[0].id, completed.id)

  const paged = await request('GET', '/api/v1/admin/orders?page=2&size=2', {
    token: admin,
  })
  assert.equal(paged.body.data.total, 3)
  assert.equal(paged.body.data.items.length, 1)

  const badStatus = await request(
    'GET',
    '/api/v1/admin/orders?status=UNKNOWN',
    { token: admin },
  )
  assert.equal(badStatus.status, 400)
  assert.equal(badStatus.body.code, 'VALIDATION_ERROR')

  const forbiddenList = await request('GET', '/api/v1/admin/orders', {
    token: sender,
  })
  assert.equal(forbiddenList.status, 403)
  assert.equal(forbiddenList.body.code, 'FORBIDDEN')

  const missingReason = await request(
    'POST',
    `/api/v1/admin/orders/${unpaid.body.data.id}/cancel`,
    { token: admin, body: {} },
  )
  assert.equal(missingReason.status, 400)
  assert.equal(missingReason.body.code, 'VALIDATION_ERROR')

  const emptyReason = await request(
    'POST',
    `/api/v1/admin/orders/${unpaid.body.data.id}/cancel`,
    { token: admin, body: { reason: '   ' } },
  )
  assert.equal(emptyReason.status, 400)
  assert.equal(emptyReason.body.code, 'VALIDATION_ERROR')

  const longReason = await request(
    'POST',
    `/api/v1/admin/orders/${unpaid.body.data.id}/cancel`,
    { token: admin, body: { reason: 'x'.repeat(201) } },
  )
  assert.equal(longReason.status, 400)
  assert.equal(longReason.body.code, 'VALIDATION_ERROR')

  const cancelledUnpaid = await request(
    'POST',
    `/api/v1/admin/orders/${unpaid.body.data.id}/cancel`,
    { token: admin, body: { reason: '长时间未支付' } },
  )
  assert.equal(cancelledUnpaid.status, 200)
  assert.equal(cancelledUnpaid.body.data.status, 'CANCELLED')
  assert.equal(cancelledUnpaid.body.data.paymentStatus, 'UNPAID')
  assert.equal(cancelledUnpaid.body.data.cancelledBy, 1)
  assert.equal(cancelledUnpaid.body.data.cancelReason, '长时间未支付')
  assert.notEqual(cancelledUnpaid.body.data.cancelledAt, null)
  assert.equal(cancelledUnpaid.body.data.refundedAt, null)

  const cancelAgain = await request(
    'POST',
    `/api/v1/admin/orders/${unpaid.body.data.id}/cancel`,
    { token: admin, body: { reason: '再次取消' } },
  )
  assert.equal(cancelAgain.status, 409)
  assert.equal(cancelAgain.body.code, 'ORDER_STATE_CONFLICT')

  const cancelledPaid = await request(
    'POST',
    `/api/v1/admin/orders/${paid.id}/cancel`,
    { token: admin, body: { reason: '骑手长时间未取件，平台取消' } },
  )
  assert.equal(cancelledPaid.status, 200)
  assert.equal(cancelledPaid.body.data.status, 'CANCELLED')
  assert.equal(cancelledPaid.body.data.paymentStatus, 'REFUNDED')
  assert.notEqual(cancelledPaid.body.data.refundedAt, null)

  const assigned = await createPaidOrder(request, sender, { weightKg: 1.2 })
  await runRiderActions(request, rider, assigned.id, [
    'grab',
    'pickup',
    'deliver',
  ])
  const cancelledDelivered = await request(
    'POST',
    `/api/v1/admin/orders/${assigned.id}/cancel`,
    { token: admin, body: { reason: '异常情况平台取消' } },
  )
  assert.equal(cancelledDelivered.status, 200)
  assert.equal(cancelledDelivered.body.data.status, 'CANCELLED')
  assert.equal(cancelledDelivered.body.data.paymentStatus, 'REFUNDED')
  assert.equal(cancelledDelivered.body.data.riderId, 4)

  const completedCancel = await request(
    'POST',
    `/api/v1/admin/orders/${completed.id}/cancel`,
    { token: admin, body: { reason: '不应成功' } },
  )
  assert.equal(completedCancel.status, 409)
  assert.equal(completedCancel.body.code, 'ORDER_STATE_CONFLICT')

  const missingOrder = await request(
    'POST',
    '/api/v1/admin/orders/999/cancel',
    { token: admin, body: { reason: '不存在' } },
  )
  assert.equal(missingOrder.status, 404)
  assert.equal(missingOrder.body.code, 'ORDER_NOT_FOUND')

  const forbiddenCancel = await request(
    'POST',
    `/api/v1/admin/orders/${paid.id}/cancel`,
    { token: sender, body: { reason: '越权' } },
  )
  assert.equal(forbiddenCancel.status, 403)
  assert.equal(forbiddenCancel.body.code, 'FORBIDDEN')
})

test('管理员统计看板口径与产品规范一致', async () => {
  const { request } = createTestServer()
  const admin = await loginAs(request, '13800000000')
  const senderA = await loginAs(request, '13800000001')
  const senderB = await loginAs(request, '13800000002')
  const approvedRider = await loginAs(request, '13800000003')

  const initial = await request('GET', '/api/v1/admin/stats', { token: admin })
  assert.equal(initial.status, 200)
  assert.deepEqual(initial.body.data, {
    senderCount: 2,
    riderApprovedCount: 1,
    riderPendingCount: 1,
    orderTotalCount: 0,
    orderStatusCounts: {
      PENDING_PAYMENT: 0,
      WAITING_RIDER: 0,
      ACCEPTED: 0,
      PICKED_UP: 0,
      DELIVERED: 0,
      COMPLETED: 0,
      CANCELLED: 0,
    },
    completionRate: 0,
    totalTransactionAmount: 0,
  })

  const registeredSender = await request('POST', '/api/v1/auth/register', {
    body: {
      phone: '13800000005',
      password: '123456',
      nickname: '统计寄件人',
      role: 'SENDER',
      senderType: 'INDIVIDUAL',
    },
  })
  assert.equal(registeredSender.status, 200)

  const registeredRider = await request('POST', '/api/v1/auth/register', {
    body: {
      phone: '13800000006',
      password: '123456',
      nickname: '统计骑手',
      role: 'RIDER',
    },
  })
  assert.equal(registeredRider.status, 200)
  const newRiderId = registeredRider.body.data.user.id
  const approved = await request(
    'PATCH',
    `/api/v1/admin/riders/${newRiderId}/review`,
    { token: admin, body: { decision: 'APPROVED' } },
  )
  assert.equal(approved.status, 200)

  const completed = await createPaidOrder(request, senderA, { weightKg: 1.2 })
  await runRiderActions(request, approvedRider, completed.id, [
    'grab',
    'pickup',
    'deliver',
  ])
  const completedConfirm = await request(
    'POST',
    `/api/v1/orders/${completed.id}/confirm`,
    { token: senderA },
  )
  assert.equal(completedConfirm.status, 200)

  const waiting = await createPaidOrder(request, senderA, { weightKg: 6.5 })
  assert.equal(waiting.status, 'WAITING_RIDER')

  const unpaid = await createOrder(request, senderB, { weightKg: 1.2 })
  assert.equal(unpaid.status, 200)
  assert.equal(unpaid.body.data.status, 'PENDING_PAYMENT')

  const cancelled = await createPaidOrder(request, senderB, { weightKg: 1.2 })
  const cancelledResponse = await request(
    'POST',
    `/api/v1/orders/${cancelled.id}/cancel`,
    { token: senderB },
  )
  assert.equal(cancelledResponse.status, 200)

  const stats = await request('GET', '/api/v1/admin/stats', { token: admin })
  assert.equal(stats.status, 200)
  assert.deepEqual(stats.body.data, {
    senderCount: 3,
    riderApprovedCount: 2,
    riderPendingCount: 1,
    orderTotalCount: 4,
    orderStatusCounts: {
      PENDING_PAYMENT: 1,
      WAITING_RIDER: 1,
      ACCEPTED: 0,
      PICKED_UP: 0,
      DELIVERED: 0,
      COMPLETED: 1,
      CANCELLED: 1,
    },
    completionRate: 0.25,
    totalTransactionAmount: 3000,
  })

  const forbiddenSender = await request('GET', '/api/v1/admin/stats', {
    token: senderA,
  })
  assert.equal(forbiddenSender.status, 403)
  assert.equal(forbiddenSender.body.code, 'FORBIDDEN')

  const forbiddenRider = await request('GET', '/api/v1/admin/stats', {
    token: approvedRider,
  })
  assert.equal(forbiddenRider.status, 403)
  assert.equal(forbiddenRider.body.code, 'FORBIDDEN')

  const anonymous = await request('GET', '/api/v1/admin/stats')
  assert.equal(anonymous.status, 401)
  assert.equal(anonymous.body.code, 'UNAUTHORIZED')
})
