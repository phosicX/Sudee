import assert from 'node:assert/strict'

import { createMockServer } from '../src/mock/server.js'

export function createTestServer(options = {}) {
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

export function createMemoryStorage() {
  const data = new Map()
  return {
    getItem: (key) => (data.has(key) ? data.get(key) : null),
    setItem: (key, value) => data.set(key, String(value)),
    removeItem: (key) => data.delete(key),
  }
}

export const senderRegistration = {
  phone: '13800000005',
  password: '123456',
  nickname: '新用户',
  role: 'SENDER',
  senderType: 'INDIVIDUAL',
}

export async function loginAs(request, phone, password = '123456') {
  const response = await request('POST', '/api/v1/auth/login', {
    body: { phone, password },
  })
  assert.equal(response.status, 200, `登录 ${phone} 应成功`)
  return response.body.data.token
}

export const orderPayload = {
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

export function createOrder(request, token, overrides = {}) {
  return request('POST', '/api/v1/orders', {
    token,
    body: { ...orderPayload, ...overrides },
  })
}

export async function createPaidOrder(request, token, overrides = {}) {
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

export async function runRiderActions(request, token, orderId, actions) {
  for (const action of actions) {
    const response = await request(
      'POST',
      `/api/v1/orders/${orderId}/${action}`,
      { token },
    )
    assert.equal(response.status, 200, `${action} 应成功`)
  }
}
