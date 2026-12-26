import http from './http'

export const authApi = {
  captcha: () => http.get('/auth/captcha'),
  register: (data) => http.post('/auth/register', data),
  login: (data) => http.post('/auth/login', data),
  logout: () => http.post('/auth/logout')
}

export const userApi = {
  profile: () => http.get('/user/profile'),
  updateProfile: (data) => http.put('/user/profile', data),
  changePassword: (data) => http.put('/user/password', data),
  favorites: () => http.get('/user/favorites'),
  toggleFavorite: (computerId) => http.post(`/user/favorites/${computerId}`)
}

export const computerApi = {
  list: (params) => http.get('/computers', { params }),
  hot: () => http.get('/computers/hot'),
  hotRank: (limit = 10) => http.get('/computers/hot-rank', { params: { limit } }),
  brands: () => http.get('/computers/brands'),
  detail: (id) => http.get(`/computers/${id}`),
  categories: () => http.get('/categories'),
  announcements: () => http.get('/announcements'),
  faqs: () => http.get('/faqs')
}

export const orderApi = {
  submitToken: () => http.get('/orders/submit-token'),
  create: (data) => http.post('/orders', data),
  list: (params) => http.get('/orders', { params }),
  detail: (id) => http.get(`/orders/${id}`),
  cancel: (id) => http.post(`/orders/${id}/cancel`),
  renew: (id, days) => http.post(`/orders/${id}/renew`, { days }),
  applyReturn: (id) => http.post(`/orders/${id}/return`),
  review: (id, data) => http.post(`/orders/${id}/review`, data)
}

export const paymentApi = {
  pay: (paymentNo, payType) => http.post(`/payments/${paymentNo}/pay`, { payType }),
  detail: (paymentNo) => http.get(`/payments/${paymentNo}`)
}

export const serviceApi = {
  tickets: (params) => http.get('/service/tickets', { params }),
  createTicket: (data) => http.post('/service/tickets', data),
  ticketDetail: (id) => http.get(`/service/tickets/${id}`),
  replyTicket: (id, content) => http.post(`/service/tickets/${id}/messages`, { content }),
  closeTicket: (id) => http.post(`/service/tickets/${id}/close`)
}

export const adminApi = {
  // 看板
  dashboard: (params) => http.get('/admin/stats/dashboard', { params }),
  // 用户
  users: (params) => http.get('/admin/users', { params }),
  updateUserStatus: (id, status) => http.put(`/admin/users/${id}/status`, { status }),
  resetUserPassword: (id) => http.put(`/admin/users/${id}/reset-password`),
  // 分类
  categories: () => http.get('/admin/categories'),
  createCategory: (data) => http.post('/admin/categories', data),
  updateCategory: (id, data) => http.put(`/admin/categories/${id}`, data),
  deleteCategory: (id) => http.delete(`/admin/categories/${id}`),
  // 电脑
  computers: (params) => http.get('/admin/computers', { params }),
  computerDetail: (id) => http.get(`/admin/computers/${id}`),
  createComputer: (data) => http.post('/admin/computers', data),
  updateComputer: (id, data) => http.put(`/admin/computers/${id}`, data),
  updateComputerStatus: (id, status) => http.put(`/admin/computers/${id}/status`, { status }),
  deleteComputer: (id) => http.delete(`/admin/computers/${id}`),
  // 订单
  orders: (params) => http.get('/admin/orders', { params }),
  orderDetail: (id) => http.get(`/admin/orders/${id}`),
  approveOrder: (id) => http.post(`/admin/orders/${id}/approve`),
  rejectOrder: (id, reason) => http.post(`/admin/orders/${id}/reject`, { reason }),
  settleReturn: (id, data) => http.post(`/admin/orders/${id}/settle-return`, data),
  // 支付流水
  payments: (params) => http.get('/admin/payments', { params }),
  // 维护
  maintenances: (params) => http.get('/admin/maintenances', { params }),
  createMaintenance: (data) => http.post('/admin/maintenances', data),
  updateMaintenance: (id, data) => http.put(`/admin/maintenances/${id}`, data),
  deleteMaintenance: (id) => http.delete(`/admin/maintenances/${id}`),
  // 客服工单
  tickets: (params) => http.get('/admin/tickets', { params }),
  ticketDetail: (id) => http.get(`/admin/tickets/${id}`),
  replyTicket: (id, content) => http.post(`/admin/tickets/${id}/messages`, { content }),
  closeTicket: (id) => http.post(`/admin/tickets/${id}/close`),
  // FAQ
  faqs: () => http.get('/admin/faqs'),
  createFaq: (data) => http.post('/admin/faqs', data),
  updateFaq: (id, data) => http.put(`/admin/faqs/${id}`, data),
  deleteFaq: (id) => http.delete(`/admin/faqs/${id}`),
  // 公告
  announcements: () => http.get('/admin/announcements'),
  createAnnouncement: (data) => http.post('/admin/announcements', data),
  updateAnnouncement: (id, data) => http.put(`/admin/announcements/${id}`, data),
  deleteAnnouncement: (id) => http.delete(`/admin/announcements/${id}`),
  // 评价
  reviews: (params) => http.get('/admin/reviews', { params }),
  replyReview: (id, reply) => http.post(`/admin/reviews/${id}/reply`, { reply }),
  deleteReview: (id) => http.delete(`/admin/reviews/${id}`)
}
