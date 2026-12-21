import { createRouter, createWebHistory } from 'vue-router'

import { useAuthStore } from '@/stores/auth'
import { roleHomePath } from '@/utils/role'

const routes = [
  { path: '/', redirect: '/login' },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/auth/LoginView.vue'),
    meta: { guestOnly: true },
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/auth/RegisterView.vue'),
    meta: { guestOnly: true },
  },
  {
    path: '/sender',
    component: () => import('@/layouts/SenderLayout.vue'),
    meta: { requiresAuth: true, role: 'SENDER' },
    children: [
      {
        path: '',
        name: 'sender-home',
        component: () => import('@/views/sender/SenderDashboardView.vue'),
      },
      {
        path: 'orders/new',
        name: 'sender-order-new',
        component: () => import('@/views/sender/NewOrderView.vue'),
      },
      {
        path: 'orders',
        name: 'sender-orders',
        component: () => import('@/views/sender/OrdersView.vue'),
      },
      {
        path: 'orders/:id',
        name: 'sender-order-detail',
        component: () => import('@/views/sender/OrderDetailView.vue'),
        props: true,
      },
    ],
  },
  {
    path: '/rider',
    component: () => import('@/layouts/RiderLayout.vue'),
    meta: { requiresAuth: true, role: 'RIDER' },
    children: [
      {
        path: '',
        name: 'rider-home',
        component: () => import('@/views/rider/RiderHomeView.vue'),
      },
      {
        path: 'hall',
        name: 'rider-hall',
        component: () => import('@/views/PlaceholderView.vue'),
        props: {
          title: '订单大厅',
          description: '订单大厅页面将在后续迭代中接入。',
        },
        meta: { requiresApprovedRider: true },
      },
      {
        path: 'orders',
        name: 'rider-orders',
        component: () => import('@/views/PlaceholderView.vue'),
        props: {
          title: '我的配送',
          description: '骑手订单列表将在后续迭代中接入。',
        },
        meta: { requiresApprovedRider: true },
      },
      {
        path: 'orders/:id',
        name: 'rider-order-detail',
        component: () => import('@/views/PlaceholderView.vue'),
        props: {
          title: '配送订单详情',
          description: '骑手订单详情将在后续迭代中接入。',
        },
        meta: { requiresApprovedRider: true },
      },
    ],
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { requiresAuth: true, role: 'ADMIN' },
    children: [
      {
        path: '',
        name: 'admin-home',
        component: () => import('@/views/PlaceholderView.vue'),
        props: {
          title: '管理端工作台',
          description: '管理端统计、审核与订单治理将在后续迭代中接入。',
        },
      },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/login' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (!auth.restored) await auth.restore()

  const requiresAuth = to.matched.some((record) => record.meta.requiresAuth)
  const guestOnly = to.matched.some((record) => record.meta.guestOnly)

  if (guestOnly) {
    return auth.isLoggedIn ? roleHomePath(auth.role) : true
  }
  if (!requiresAuth) return true

  if (!auth.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  const requiredRole = to.matched.find((record) => record.meta.role)?.meta.role
  if (requiredRole && auth.role !== requiredRole) {
    return roleHomePath(auth.role)
  }

  const requiresApprovedRider = to.matched.some(
    (record) => record.meta.requiresApprovedRider,
  )
  if (requiresApprovedRider && !auth.isApprovedRider) {
    return { name: 'rider-home' }
  }

  return true
})

export default router
