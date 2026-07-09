import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/Login.vue')
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('@/views/Register.vue')
    },
    {
      path: '/drive',
      name: 'drive',
      meta: { requiresAuth: true },  // 标记：需要登录
      component: () => import('@/views/DriveHome.vue')
    },
    {
      path: '/',
      redirect: '/drive'
    }
  ]
})

// ===== 全局路由守卫 =====
// 每次页面跳转前检查：如果目标页需要登录但没 token → 强制跳到登录页
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.meta.requiresAuth && !token) {
    // 需要登录但没 token → 去登录页
    next('/login')
  } else if ((to.path === '/login' || to.path === '/register') && token) {
    // 已登录还去登录页 → 直接进网盘
    next('/drive')
  } else {
    next()
  }
})

export default router
