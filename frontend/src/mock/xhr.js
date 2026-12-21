const STATUS_TEXT = {
  200: 'OK',
  400: 'Bad Request',
  401: 'Unauthorized',
  403: 'Forbidden',
  404: 'Not Found',
  409: 'Conflict',
  500: 'Internal Server Error',
}

/**
 * Mock.js 的 XHR 拦截默认总是返回 HTTP 200，也不把请求头暴露给模板函数。
 * 这里扩展它的 send：把请求头交给模板，并允许模板返回 { status, body }。
 */
export function installMockXhrBridge(Mock) {
  const XHR = Mock?.XHR
  if (!XHR || XHR.prototype.__sudeeBridgeInstalled) return
  const originalSend = XHR.prototype.send

  XHR.prototype.__sudeeBridgeInstalled = true
  XHR.prototype.send = function send(data) {
    if (!this.match) return originalSend.call(this, data)

    const that = this
    this.custom.options.body = data
    this.setRequestHeader('X-Requested-With', 'MockXMLHttpRequest')
    this.dispatchEvent(new Event('loadstart'))

    const finish = () => {
      that.readyState = 2
      that.dispatchEvent(new Event('readystatechange'))
      that.readyState = 3
      that.dispatchEvent(new Event('readystatechange'))

      let result
      try {
        const template = that.custom.template
        const options = that.custom.options
        options.headers = that.custom.requestHeaders
        result =
          typeof template.template === 'function'
            ? template.template(options)
            : Mock.mock(template.template)
      } catch {
        result = {
          status: 500,
          body: {
            code: 'INTERNAL_ERROR',
            message: '服务器内部错误',
            data: null,
          },
        }
      }

      const hasEnvelope =
        result !== null &&
        typeof result === 'object' &&
        'status' in result &&
        'body' in result
      const status = hasEnvelope ? result.status : 200
      const body = hasEnvelope ? result.body : result

      that.status = status
      that.statusText = STATUS_TEXT[status] ?? ''
      that.response = that.responseText = JSON.stringify(body, null, 4)
      that.readyState = 4
      that.dispatchEvent(new Event('readystatechange'))
      that.dispatchEvent(new Event('load'))
      that.dispatchEvent(new Event('loadend'))
    }

    if (this.custom.async) {
      setTimeout(finish, this.custom.timeout)
    } else {
      finish()
    }
  }
}
