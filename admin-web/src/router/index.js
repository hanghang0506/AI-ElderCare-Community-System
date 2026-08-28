import { createRouter, createWebHistory } from 'vue-router'
import { readAuth, userFromToken } from '@/utils/token-storage'
import AdminLayout from '@/layouts/AdminLayout.vue'

const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { title: '管理员登录', public: true } },
  {
    path: '/', component: AdminLayout, redirect: '/dashboard', meta: { role: 'ADMIN' }, children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('@/views/DashboardView.vue'), meta: { title: '运营总览', icon: 'DataAnalysis', role: 'ADMIN' } },
      { path: 'members', name: 'members', component: () => import('@/views/MemberView.vue'), meta: { title: '会员管理', icon: 'User', role: 'ADMIN' } },
      { path: 'messages', name: 'messages', component: () => import('@/views/MessageView.vue'), meta: { title: '消息通知', icon: 'Bell', role: 'ADMIN' } },
      { path: 'activities', name: 'activities', component: () => import('@/views/ActivityView.vue'), meta: { title: '社区活动', icon: 'Calendar', role: 'ADMIN' } },
      { path: 'packages', name: 'packages', component: () => import('@/views/PackageView.vue'), meta: { title: '体检套餐', icon: 'FirstAidKit', role: 'ADMIN' } },
      { path: 'appointments', name: 'appointments', component: () => import('@/views/AppointmentView.vue'), meta: { title: '预约与报告', icon: 'Tickets', role: 'ADMIN' } },
      { path: 'questionnaires', name: 'questionnaires', component: () => import('@/views/QuestionnaireView.vue'), meta: { title: '健康评测', icon: 'DocumentChecked', role: 'ADMIN' } },
      { path: 'config', name: 'config', component: () => import('@/views/ConfigView.vue'), meta: { title: '系统配置', icon: 'Setting', role: 'ADMIN' } },
    ],
  },
  { path: '/403', name: 'forbidden', component: () => import('@/views/ForbiddenView.vue'), meta: { title: '无权限', public: true } },
  { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFoundView.vue'), meta: { title: '页面不存在', public: true } },
]

const router = createRouter({ history: createWebHistory(), routes, scrollBehavior: () => ({ top: 0 }) })

router.beforeEach((to) => {
  document.title = `${to.meta.title || '管理中心'} | ${import.meta.env.VITE_APP_TITLE || '颐养云'}`
  if (to.meta.public) {
    if (to.name === 'login') {
      const auth = readAuth()
      if (auth.accessToken && userFromToken(auth.accessToken)?.role === 'ADMIN') return '/dashboard'
    }
    return true
  }
  const auth = readAuth()
  const user = auth.user || userFromToken(auth.accessToken)
  if (!auth.accessToken || !user) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.meta.role && user.role !== to.meta.role) return '/403'
  return true
})

export default router
