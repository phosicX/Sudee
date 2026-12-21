import request from './request'

export const ridersApi = {
  listHall: (params = {}) => request.get('/riders/hall', { params }),
  grab: (id) => request.post(`/orders/${id}/grab`),
  pickup: (id) => request.post(`/orders/${id}/pickup`),
  deliver: (id) => request.post(`/orders/${id}/deliver`),
  getMyEarnings: () => request.get('/riders/me/earnings'),
}
