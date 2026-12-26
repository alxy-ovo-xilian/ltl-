import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页', group: '工作台' }
      },
      {
        path: 'club',
        name: 'ClubList',
        component: () => import('@/views/club/index.vue'),
        meta: { title: '跑团广场', group: '社群运营' }
      },
      {
        path: 'club/detail/:id',
        name: 'ClubDetail',
        component: () => import('@/views/club/detail.vue'),
        meta: { title: '跑团详情', group: '跑团广场', parent: '/club' }
      },
      {
        path: 'activity',
        name: 'ActivityList',
        component: () => import('@/views/activity/index.vue'),
        meta: { title: '活动管理', group: '社群运营' }
      },
      {
        path: 'activity/detail/:id',
        name: 'ActivityDetail',
        component: () => import('@/views/activity/detail.vue'),
        meta: { title: '活动详情', group: '活动管理', parent: '/activity' }
      },
      {
        path: 'checkin',
        name: 'Checkin',
        component: () => import('@/views/checkin/index.vue'),
        meta: { title: '签到管理', group: '社群运营' }
      },
      {
        path: 'fee',
        name: 'Fee',
        component: () => import('@/views/fee/index.vue'),
        meta: { title: '费用管理', group: '运营管理' }
      },
      {
        path: 'point',
        name: 'Point',
        component: () => import('@/views/point/index.vue'),
        meta: { title: '积分激励', group: '运营管理' }
      },
      {
        path: 'content',
        name: 'Content',
        component: () => import('@/views/content/index.vue'),
        meta: { title: '相册公告', group: '运营管理' }
      },
      {
        path: 'stats',
        name: 'Stats',
        component: () => import('@/views/stats/index.vue'),
        meta: { title: '出勤统计', group: '运营管理' }
      },
      {
        path: 'system/user',
        name: 'SystemUser',
        component: () => import('@/views/system/user.vue'),
        meta: { title: '用户管理', group: '系统管理', roles: ['ADMIN'] }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：校验登录 + 角色
router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  const token = userStore.token

  // 公开页面直接放行
  if (to.meta.public) {
    // 已登录还去登录页 → 回首页
    if (token && to.path === '/login') {
      return next('/dashboard')
    }
    return next()
  }

  // 未登录 → 去登录页
  if (!token) {
    return next({ path: '/login', query: { redirect: to.fullPath } })
  }

  // 角色校验（前端体验；真正权限在后端）
  if (to.meta.roles && to.meta.roles.length) {
    const ok = to.meta.roles.some((r) => userStore.roles.includes(r))
    if (!ok) {
      return next('/dashboard')
    }
  }

  next()
})

export default router
