import request from './request'

export const adminApi = {
  listUsers: (params = {}) => request.get('/admin/users', { params }),
  updateUserStatus: (id, payload) =>
    request.patch(`/admin/users/${id}/status`, payload),
  reviewRider: (id, payload) =>
    request.patch(`/admin/riders/${id}/review`, payload),
  listOrders: (params = {}) => request.get('/admin/orders', { params }),
  cancelOrder: (id, payload) =>
    request.post(`/admin/orders/${id}/cancel`, payload),
  getStats: () => request.get('/admin/stats'),
}
