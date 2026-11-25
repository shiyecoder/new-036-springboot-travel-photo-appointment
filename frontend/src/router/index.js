import { createRouter, createWebHistory } from 'vue-router'
import { store } from '../store/user'

/**
 * 路由划分：
 * - 后台（店长 / 摄影师 / 修图师）走 AdminLayout，meta.roles 控制可见性
 * - 门户（客户）走 PortalLayout，路径统一 /p/*
 */
const backstage = [
  { path: '', redirect: '/dashboard' },
  { path: 'dashboard', name: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '工作台' } },
  { path: 'packages', name: 'packages', component: () => import('../views/Packages.vue'), meta: { title: '套餐管理', roles: ['manager'] } },
  { path: 'photographers', name: 'photographers', component: () => import('../views/Photographers.vue'), meta: { title: '摄影师管理', roles: ['manager'] } },
  { path: 'slots', name: 'slots', component: () => import('../views/Slots.vue'), meta: { title: '档期管理', roles: ['manager'] } },
  { path: 'orders', name: 'orders', component: () => import('../views/Orders.vue'), meta: { title: '订单管理', roles: ['manager', 'photographer'] } },
  { path: 'selections', name: 'selections', component: () => import('../views/Selections.vue'), meta: { title: '选片审核', roles: ['manager'] } },
  { path: 'retouch', name: 'retouch', component: () => import('../views/Retouch.vue'), meta: { title: '修片派单', roles: ['manager'] } },
  { path: 'deliveries', name: 'deliveries', component: () => import('../views/Deliveries.vue'), meta: { title: '交付管理', roles: ['manager'] } },
  { path: 'reworks', name: 'reworks', component: () => import('../views/Reworks.vue'), meta: { title: '返工管理', roles: ['manager'] } },
  { path: 'settlements', name: 'settlements', component: () => import('../views/Settlements.vue'), meta: { title: '结算管理', roles: ['manager'] } },
  { path: 'stats', name: 'stats', component: () => import('../views/Stats.vue'), meta: { title: '统计分析', roles: ['manager'] } },
  { path: 'notices', name: 'notices', component: () => import('../views/Notices.vue'), meta: { title: '公告管理', roles: ['manager'] } },
  { path: 'users', name: 'users', component: () => import('../views/system/SysUsers.vue'), meta: { title: '用户管理', roles: ['manager'] } },
  { path: 'roles', name: 'roles', component: () => import('../views/system/SysRoles.vue'), meta: { title: '角色管理', roles: ['manager'] } },
  { path: 'menus', name: 'menus', component: () => import('../views/system/SysMenus.vue'), meta: { title: '菜单管理', roles: ['manager'] } },
  { path: 'my-slots', name: 'mySlots', component: () => import('../views/MySlots.vue'), meta: { title: '我的档期', roles: ['photographer'] } },
  { path: 'my-shoots', name: 'myShoots', component: () => import('../views/MyShoots.vue'), meta: { title: '我的拍摄单', roles: ['photographer'] } },
  { path: 'my-tasks', name: 'myTasks', component: () => import('../views/MyTasks.vue'), meta: { title: '修片任务', roles: ['retoucher'] } },
  { path: 'profile', name: 'profile', component: () => import('../views/Profile.vue'), meta: { title: '个人中心' } }
]

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/Login.vue'), meta: { public: true } },
  { path: '/', component: () => import('../layout/AdminLayout.vue'), children: backstage },
  {
    path: '/p',
    component: () => import('../layout/PortalLayout.vue'),
    children: [
      { path: '', redirect: '/p/home' },
      { path: 'home', name: 'pHome', component: () => import('../views/portal/PHome.vue'), meta: { title: '首页' } },
      { path: 'packages', name: 'pPackages', component: () => import('../views/portal/PPackages.vue'), meta: { title: '全部套餐' } },
      { path: 'package/:id', name: 'pPackageDetail', component: () => import('../views/portal/PPackageDetail.vue'), meta: { title: '套餐详情' } },
      { path: 'orders', name: 'pOrders', component: () => import('../views/portal/POrders.vue'), meta: { title: '我的订单' } },
      { path: 'select/:orderId', name: 'pSelect', component: () => import('../views/portal/PSelect.vue'), meta: { title: '在线选片' } },
      { path: 'progress/:orderId', name: 'pProgress', component: () => import('../views/portal/PProgress.vue'), meta: { title: '修片进度' } },
      { path: 'profile', name: 'pProfile', component: () => import('../views/portal/PProfile.vue'), meta: { title: '我的' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.meta.public) return true
  if (!store.token) return { path: '/login', query: { redirect: to.fullPath } }
  // 客户端只能进门户，后台角色不能进客户端门户
  const isPortal = to.path === '/p' || to.path.startsWith('/p/')
  if (store.isCustomer && !isPortal) return '/p/home'
  if (!store.isCustomer && isPortal) return '/dashboard'
  // 角色不符时回到该角色自己的默认页
  if (to.meta.roles && !to.meta.roles.includes(store.roleCode)) {
    return store.isPhotographer ? '/my-slots' : store.isRetoucher ? '/my-tasks' : '/dashboard'
  }
  return true
})

router.afterEach((to) => {
  document.title = (to.meta.title ? to.meta.title + ' · ' : '') + '旅拍智约 · 旅拍预约与修片交付管理系统'
})

export default router
