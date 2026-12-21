const EARTH_RADIUS_KM = 6371
const DISTANCE_FACTOR = 1.3
const BASE_DISTANCE_FEE = 600
const INCLUDED_DISTANCE_KM = 3
const EXTRA_DISTANCE_FEE = 200
const INCLUDED_WEIGHT_KG = 5
const EXTRA_WEIGHT_FEE = 100

/** 平台预置区域，与 docs/spec/data-model.md 4.2 节保持一致（坐标为模拟值）。 */
export const DISTRICTS = [
  { id: 1, name: '中心区', latitude: 30.26, longitude: 120.16 },
  { id: 2, name: '东城区', latitude: 30.26, longitude: 120.21 },
  { id: 3, name: '西城区', latitude: 30.26, longitude: 120.11 },
  { id: 4, name: '南湖区', latitude: 30.21, longitude: 120.16 },
  { id: 5, name: '北站区', latitude: 30.31, longitude: 120.16 },
  { id: 6, name: '大学城', latitude: 30.23, longitude: 120.22 },
  { id: 7, name: '高新区', latitude: 30.3, longitude: 120.21 },
  { id: 8, name: '空港区', latitude: 30.33, longitude: 120.1 },
]

function toRadians(degrees) {
  return (degrees * Math.PI) / 180
}

/** 两点之间的球面距离（km），使用 haversine 公式与地球半径 6371 km。 */
export function haversineKm(from, to) {
  const deltaLat = toRadians(to.latitude - from.latitude)
  const deltaLng = toRadians(to.longitude - from.longitude)
  const fromLat = toRadians(from.latitude)
  const toLat = toRadians(to.latitude)
  const h =
    Math.sin(deltaLat / 2) ** 2 +
    Math.cos(fromLat) * Math.cos(toLat) * Math.sin(deltaLng / 2) ** 2
  return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(h)))
}

/** 按产品规范 6.1 节计算模拟距离与费用，金额单位为分。 */
export function calculateQuote(pickupDistrict, deliveryDistrict, weightKg) {
  const distanceKm = Math.max(
    1,
    Math.ceil(haversineKm(pickupDistrict, deliveryDistrict) * DISTANCE_FACTOR),
  )
  const distanceFee =
    BASE_DISTANCE_FEE +
    Math.max(0, distanceKm - INCLUDED_DISTANCE_KM) * EXTRA_DISTANCE_FEE
  // 重量最多两位小数，先归一化到两位小数以避免浮点误差导致向上取整多收 1 元。
  const overweightKg =
    Math.round((weightKg - INCLUDED_WEIGHT_KG) * 100) / 100
  const weightFee =
    Math.ceil(Math.max(0, overweightKg)) * EXTRA_WEIGHT_FEE
  return {
    distanceKm,
    distanceFee,
    weightFee,
    totalAmount: distanceFee + weightFee,
  }
}
