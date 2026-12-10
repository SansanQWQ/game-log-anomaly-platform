import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '../utils/auth'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('../views/Register.vue'),
    meta: { public: true, title: '注册' }
  },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '监控总览', subtitle: '实时掌握游戏服务器日志与异常态势' }
      },
      {
        path: 'servers',
        name: 'servers',
        component: () => import('../views/Servers.vue'),
        meta: { title: '服务器管理', subtitle: '维护游戏服务器节点与运行状态' }
      },
      {
        path: 'logs',
        name: 'logs',
        component: () => import('../views/Logs.vue'),
        meta: { title: '日志检索', subtitle: '按服务器、级别与关键字定位问题日志' }
      },
      {
        path: 'anomalies',
        name: 'anomalies',
        component: () => import('../views/Anomalies.vue'),
        meta: { title: '异常中心', subtitle: '跟踪异常从发现到解决的完整闭环' }
      },
      {
        path: 'rules',
        name: 'rules',
        component: () => import('../views/Rules.vue'),
        meta: { title: '检测规则', subtitle: '配置错误风暴、关键字与日志量检测策略' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const token = getToken()
  if (to.meta.public) {
    if (token && (to.path === '/login' || to.path === '/register')) {
      return '/dashboard'
    }
    return true
  }
  if (!token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router
