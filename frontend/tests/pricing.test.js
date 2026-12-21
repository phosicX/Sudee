import test from 'node:test'
import assert from 'node:assert/strict'

import { DISTRICTS, calculateQuote } from '../src/mock/pricing.js'

const district = (id) => DISTRICTS.find((item) => item.id === id)

test('同区域配送按最小 1 km 计价', () => {
  const quote = calculateQuote(district(1), district(1), 5)
  assert.deepEqual(quote, {
    distanceKm: 1,
    distanceFee: 600,
    weightFee: 0,
    totalAmount: 600,
  })
})

test('中心区到东城区 7 km、6.5 kg 的报价符合规范示例', () => {
  const quote = calculateQuote(district(1), district(2), 6.5)
  assert.deepEqual(quote, {
    distanceKm: 7,
    distanceFee: 1400,
    weightFee: 200,
    totalAmount: 1600,
  })
})

test('中心区到空港区 13 km、10 kg 的报价', () => {
  const quote = calculateQuote(district(1), district(8), 10)
  assert.deepEqual(quote, {
    distanceKm: 13,
    distanceFee: 2600,
    weightFee: 500,
    totalAmount: 3100,
  })
})

test('重量费在超过 5 kg 后按整公斤向上取整', () => {
  const atLimit = calculateQuote(district(1), district(2), 5)
  assert.equal(atLimit.weightFee, 0)

  const justOver = calculateQuote(district(1), district(2), 5.01)
  assert.equal(justOver.weightFee, 100)

  const oneAndHalfOver = calculateQuote(district(1), district(2), 6.5)
  assert.equal(oneAndHalfOver.weightFee, 200)
})

test('超过 3 km 后每公里加收 200 分', () => {
  const quote = calculateQuote(district(1), district(4), 0.1)
  assert.deepEqual(quote, {
    distanceKm: 8,
    distanceFee: 1600,
    weightFee: 0,
    totalAmount: 1600,
  })
})
