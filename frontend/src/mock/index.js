import MockModule from 'mockjs'
import { createBrowserStorage } from './db.js'
import { createMockServer } from './server.js'
import { installMockXhrBridge } from './xhr.js'

const Mock = MockModule?.default ?? MockModule
const server = createMockServer({ storage: createBrowserStorage() })
let installed = false

/** 在应用启动、发送任何请求之前调用，用 Mock.js 拦截 /api/v1 下的 XHR。 */
export function setupMock() {
  if (installed) return
  installed = true
  installMockXhrBridge(Mock)
  for (const method of ['get', 'post', 'patch', 'put', 'delete']) {
    Mock.mock(/^\/api\/v1\//, method, (options) =>
      server.handle({
        method: options.type,
        url: options.url,
        headers: options.headers ?? {},
        body: options.body,
      }),
    )
  }
}

/** 仅 Mock 演示使用：由已通过审核的骑手推进订单状态。 */
export function simulateRiderAction(orderId, action) {
  return server.simulateRiderAction(orderId, action)
}

/** 仅 Mock 演示使用：清空本地 Mock 数据并恢复种子数据。 */
export function resetMockData() {
  server.reset()
}
