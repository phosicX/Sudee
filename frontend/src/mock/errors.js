export class MockApiError extends Error {
  constructor(status, code, message) {
    super(message)
    this.name = 'MockApiError'
    this.status = status
    this.code = code
  }
}

export function validationError(message) {
  return new MockApiError(400, 'VALIDATION_ERROR', `参数校验失败：${message}`)
}
