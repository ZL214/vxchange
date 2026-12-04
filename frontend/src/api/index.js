import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 20000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('vx_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number') {
      if (body.code === 0) {
        return body.data
      }
      if (body.code === 401) {
        localStorage.removeItem('vx_token')
        localStorage.removeItem('vx_user')
        if (location.hash.indexOf('/login') === -1) {
          location.hash = '#/login'
        }
      }
      ElMessage.error(body.message || '操作失败')
      return Promise.reject(new Error(body.message || '操作失败'))
    }
    return body
  },
  (error) => {
    ElMessage.error(error.message || '网络异常，请检查后端是否启动')
    return Promise.reject(error)
  }
)

/* ---------------- 账号 ---------------- */
export const authApi = {
  login: (data) => http.post('/auth/login', data),
  register: (data) => http.post('/auth/register', data),
  me: () => http.get('/auth/me'),
  updateProfile: (data) => http.put('/auth/profile', data),
  changePassword: (data) => http.put('/auth/password', data)
}

/* ---------------- 公开市场 ---------------- */
export const publicApi = {
  home: () => http.get('/public/home'),
  products: (params) => http.get('/public/products', { params }),
  product: (id) => http.get(`/public/products/${id}`),
  hot: (limit = 6) => http.get('/public/hot', { params: { limit } }),
  config: () => http.get('/public/config'),
  notices: () => http.get('/public/notices')
}

/* ---------------- 卖家商品 ---------------- */
export const productApi = {
  create: (data) => http.post('/products', data),
  update: (id, data) => http.put(`/products/${id}`, data),
  my: (status) => http.get('/products/my', { params: { status } }),
  off: (id) => http.put(`/products/${id}/off`),
  on: (id) => http.put(`/products/${id}/on`),
  manageDetail: (id) => http.get(`/products/${id}/manage`)
}

/* ---------------- 订单 ---------------- */
export const orderApi = {
  preview: (params) => http.get('/orders/preview', { params }),
  create: (data) => http.post('/orders', data),
  pay: (id) => http.post(`/orders/${id}/pay`),
  cancel: (id, reason) => http.post(`/orders/${id}/cancel`, { reason }),
  buyer: (status) => http.get('/orders/buyer', { params: { status } }),
  seller: (status) => http.get('/orders/seller', { params: { status } }),
  detail: (id) => http.get(`/orders/${id}`),
  account: (id) => http.get(`/orders/${id}/account`),
  deliver: (id, data) => http.post(`/orders/${id}/deliver`, data),
  extend: (id) => http.post(`/orders/${id}/extend`),
  confirm: (id) => http.post(`/orders/${id}/confirm`),
  finishRent: (id) => http.post(`/orders/${id}/finish-rent`)
}

/* ---------------- 纠纷 ---------------- */
export const disputeApi = {
  create: (orderId, data) => http.post('/disputes', data, { params: { orderId } }),
  my: () => http.get('/disputes/my'),
  seller: () => http.get('/disputes/seller'),
  detail: (id) => http.get(`/disputes/${id}`),
  reply: (id, content) => http.post(`/disputes/${id}/reply`, { content }),
  evidence: (id, images) => http.post(`/disputes/${id}/evidence`, { images })
}

/* ---------------- 评价 ---------------- */
export const reviewApi = {
  create: (orderId, data) => http.post(`/reviews/orders/${orderId}`, data),
  reply: (id, content) => http.post(`/reviews/${id}/reply`, { content }),
  byProduct: (productId) => http.get(`/reviews/product/${productId}`),
  bySeller: (sellerId) => http.get(`/reviews/seller/${sellerId}`)
}

/* ---------------- 钱包 ---------------- */
export const walletApi = {
  info: () => http.get('/wallet'),
  withdraw: (amount) => http.post('/wallet/withdrawals', { amount }),
  addAccount: (data) => http.post('/wallet/accounts', data),
  setDefault: (id) => http.put(`/wallet/accounts/${id}/default`),
  removeAccount: (id) => http.delete(`/wallet/accounts/${id}`)
}

/* ---------------- 消息 ---------------- */
export const notifyApi = {
  list: (unread = false) => http.get('/notifications', { params: { unread } }),
  unreadCount: () => http.get('/notifications/unread-count'),
  read: (id) => http.put(`/notifications/${id}/read`),
  readAll: () => http.put('/notifications/read-all')
}

/* ---------------- 后台 ---------------- */
export const adminApi = {
  stats: () => http.get('/admin/stats'),
  products: (status) => http.get('/admin/products', { params: { status } }),
  approve: (id) => http.post(`/admin/products/${id}/approve`),
  reject: (id, reason) => http.post(`/admin/products/${id}/reject`, { reason }),
  offShelf: (id, reason) => http.post(`/admin/products/${id}/off`, { reason }),
  disputes: (state) => http.get('/admin/disputes', { params: { state } }),
  dispute: (id) => http.get(`/admin/disputes/${id}`),
  judge: (id, data) => http.post(`/admin/disputes/${id}/judge`, data),
  withdrawals: (status) => http.get('/admin/withdrawals', { params: { status } }),
  approveWithdraw: (id) => http.post(`/admin/withdrawals/${id}/approve`),
  rejectWithdraw: (id, note) => http.post(`/admin/withdrawals/${id}/reject`, { note }),
  users: (keyword) => http.get('/admin/users', { params: { keyword } }),
  warn: (id, reason) => http.post(`/admin/users/${id}/warn`, { reason }),
  ban: (id, reason) => http.post(`/admin/users/${id}/ban`, { reason }),
  unban: (id) => http.post(`/admin/users/${id}/unban`),
  orders: (status) => http.get('/admin/orders', { params: { status } }),
  reviews: () => http.get('/admin/reviews'),
  config: () => http.get('/admin/config'),
  updateConfig: (values) => http.put('/admin/config', { values }),
  notices: () => http.get('/admin/notices'),
  addNotice: (data) => http.post('/admin/notices', data),
  removeNotice: (id) => http.delete(`/admin/notices/${id}`),
  logs: () => http.get('/admin/logs')
}

/* ---------------- 上传 ---------------- */
export const uploadApi = {
  image: (file) => {
    const form = new FormData()
    form.append('file', file)
    return http.post('/upload', form, { headers: { 'Content-Type': 'multipart/form-data' } })
  }
}

export default http
