/** 让列表页只接受最后一次请求的结果，避免筛选 / 分页切换时旧响应覆盖新响应。 */
export function createRequestTracker() {
  let latest = 0
  return {
    begin() {
      latest += 1
      return latest
    },
    isLatest(token) {
      return token === latest
    },
  }
}
