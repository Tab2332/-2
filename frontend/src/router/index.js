import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const routes = [
  {
    path: '/',
    component: () => import('@/layouts/UserLayout.vue'),
    children: [
      { path: '', name: 'home', component: () => import('@/views/Home.vue'), meta: { title: '首页' } },
      { path: 'computers', name: 'computers', component: () => import('@/views/ComputerList.vue'), meta: { title: '找电脑' } },
      { path: 'rank', name: 'rank', component: () => import('@/views/HotRank.vue'), meta: { title: '人气榜' } },
      { path: 'computers/:id', name: 'computer-detail', component: () => import('@/views/ComputerDetail.vue'), meta: { title: '电脑详情' } },
      { path: 'checkout/:id', name: 'checkout', component: () => import('@/views/Checkout.vue'), meta: { title: '确认订单', requiresAuth: true } },
      { path: 'pay/:orderId', name: 'pay', component: () => import('@/views/Pay.vue'), meta: { title: '订单支付', requiresAuth: true } },
      { path: 'orders', name: 'orders', component: () => import('@/views/Orders.vue'), meta: { title: '我的订单', requiresAuth: true } },
      { path: 'favorites', name: 'favorites', component: () => import('@/views/Favorites.vue'), meta: { title: '我的收藏', requiresAuth: true } },
      { path: 'profile', name: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', requiresAuth: true } },
      { path: 'service', name: 'service', component: () => import('@/views/Service.vue'), meta: { title: '服务中心' } }
    ]
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录 / 注册' }
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: '/admin/dashboard',
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      { path: 'dashboard', name: 'admin-dashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: { title: '数据看板' } },
      { path: 'computers', name: 'admin-computers', component: () => import('@/views/admin/Computers.vue'), meta: { title: '电脑管理' } },
      { path: 'categories', name: 'admin-categories', component: () => import('@/views/admin/Categories.vue'), meta: { title: '分类管理' } },
      { path: 'orders', name: 'admin-orders', component: () => import('@/views/admin/Orders.vue'), meta: { title: '订单管理' } },
      { path: 'payments', name: 'admin-payments', component: () => import('@/views/admin/Payments.vue'), meta: { title: '支付流水' } },
      { path: 'users', name: 'admin-users', component: () => import('@/views/admin/Users.vue'), meta: { title: '用户管理' } },
      { path: 'maintenance', name: 'admin-maintenance', component: () => import('@/views/admin/Maintenance.vue'), meta: { title: '运维管理' } },
      { path: 'tickets', name: 'admin-tickets', component: () => import('@/views/admin/Tickets.vue'), meta: { title: '客服与帮助' } },
      { path: 'announcements', name: 'admin-announcements', component: () => import('@/views/admin/Announcements.vue'), meta: { title: '公告管理' } },
      { path: 'reviews', name: 'admin-reviews', component: () => import('@/views/admin/Reviews.vue'), meta: { title: '评价管理' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth', top: 84 }
    return { top: 0 }
  }
})

// 全局前置守卫实现“登录校验 + 角色权限”：设置页面标题；requiresAuth 未登录跳 /login 并把当前地址放进 redirect；
// requiresAdmin 非管理员直接提示并拦回首页；已登录用户访问 /login 会被重定向到对应首页
router.beforeEach((to) => {
  document.title = (to.meta.title ? to.meta.title + ' · ' : '') + '极客租 GeekRent'
  const auth = useAuthStore()
  if (to.meta.requiresAuth && !auth.isLogin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin) {
    if (!auth.isLogin) return { path: '/login', query: { redirect: to.fullPath } }
    if (!auth.isAdmin) {
      ElMessage.warning('该页面仅管理员可访问')
      return { path: '/' }
    }
  }
  if (to.name === 'login' && auth.isLogin) {
    return auth.isAdmin ? '/admin/dashboard' : '/'
  }
  return true
})

export default router
