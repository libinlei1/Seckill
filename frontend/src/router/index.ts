import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: () => import('@/views/SeckillManagement.vue'),
      meta: {
        title: '物联网抢答器管理系统'
      }
    },
    {
      path: '/monitor/:password',
      name: 'monitor',
      component: () => import('@/views/RealtimeMonitor.vue'),
      meta: {
        title: '实时抢答监控'
      }
    }
  ]
})

// 路由守卫 - 设置页面标题
router.beforeEach((to, from, next) => {
  if (to.meta.title) {
    document.title = to.meta.title as string
  }
  next()
})

export default router

