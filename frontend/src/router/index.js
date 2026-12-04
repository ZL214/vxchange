import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/Login.vue')
  },
  {
    path: '/',
    component: () => import('@/layout/BuyerLayout.vue'),
    children: [
      { path: '', name: 'home', component: () => import('@/views/buyer/Home.vue') },
      { path: 'market', name: 'market', component: () => import('@/views/buyer/Market.vue') },
      { path: 'product/:id', name: 'product', component: () => import('@/views/buyer/ProductDetail.vue') },
      {
        path: 'orders',
        name: 'orders',
        meta: { auth: true },
        component: () => import('@/views/buyer/Orders.vue')
      },
      {
        path: 'orders/:id',
        name: 'orderDetail',
        meta: { auth: true },
        component: () => import('@/views/common/OrderDetail.vue')
      },
      {
        path: 'refunds',
        name: 'refunds',
        meta: { auth: true },
        component: () => import('@/views/buyer/Refunds.vue')
      },
      {
        path: 'disputes',
        name: 'myDisputes',
        meta: { auth: true },
        component: () => import('@/views/buyer/MyDisputes.vue')
      },
      {
        path: 'notifications',
        name: 'notifications',
        meta: { auth: true },
        component: () => import('@/views/common/Notifications.vue')
      },
      {
        path: 'profile',
        name: 'profile',
        meta: { auth: true },
        component: () => import('@/views/common/Profile.vue')
      }
    ]
  },
  {
    path: '/seller',
    component: () => import('@/layout/SellerLayout.vue'),
    meta: { auth: true },
    children: [
      { path: '', name: 'sellerDash', component: () => import('@/views/seller/Dashboard.vue') },
      { path: 'products', name: 'sellerProducts', component: () => import('@/views/seller/Products.vue') },
      { path: 'publish', name: 'sellerPublish', component: () => import('@/views/seller/Publish.vue') },
      { path: 'publish/:id', name: 'sellerEdit', component: () => import('@/views/seller/Publish.vue') },
      { path: 'orders', name: 'sellerOrders', component: () => import('@/views/seller/Orders.vue') },
      {
        path: 'orders/:id',
        name: 'sellerOrderDetail',
        component: () => import('@/views/common/OrderDetail.vue')
      },
      { path: 'wallet', name: 'sellerWallet', component: () => import('@/views/seller/Wallet.vue') },
      { path: 'disputes', name: 'sellerDisputes', component: () => import('@/views/seller/Disputes.vue') }
    ]
  },
  {
    path: '/admin',
    component: () => import('@/layout/AdminLayout.vue'),
    meta: { auth: true, admin: true },
    children: [
      { path: '', name: 'adminDash', component: () => import('@/views/admin/Dashboard.vue') },
      { path: 'audit', name: 'adminAudit', component: () => import('@/views/admin/Audit.vue') },
      { path: 'disputes', name: 'adminDisputes', component: () => import('@/views/admin/Disputes.vue') },
      { path: 'withdraw', name: 'adminWithdraw', component: () => import('@/views/admin/Withdraw.vue') },
      { path: 'users', name: 'adminUsers', component: () => import('@/views/admin/Users.vue') },
      { path: 'config', name: 'adminConfig', component: () => import('@/views/admin/Config.vue') }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('vx_token')
  const user = JSON.parse(localStorage.getItem('vx_user') || 'null')
  const needAuth = to.meta.auth || to.matched.some((r) => r.meta.auth)
  const needAdmin = to.meta.admin || to.matched.some((r) => r.meta.admin)

  if (to.path === '/login') {
    if (token) {
      return next(user?.role === 'ADMIN' ? '/admin' : '/')
    }
    return next()
  }
  if (needAuth && !token) {
    return next({ path: '/login', query: { redirect: to.fullPath } })
  }
  if (needAdmin && user?.role !== 'ADMIN') {
    return next('/')
  }
  next()
})

export default router
