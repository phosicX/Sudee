import request from './request'

export const ordersApi = {
  quote: (payload) => request.post('/orders/quote', payload),
  create: (payload) => request.post('/orders', payload),
  list: (params = {}) => request.get('/orders', { params }),
  get: (id) => request.get(`/orders/${id}`),
  pay: (id) => request.post(`/orders/${id}/pay`),
  cancel: (id, payload = {}) => request.post(`/orders/${id}/cancel`, payload),
  confirm: (id) => request.post(`/orders/${id}/confirm`),
}
