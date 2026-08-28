import { createRouter, createWebHistory } from 'vue-router'
import MemberLayout from '@/layouts/MemberLayout.vue'
import { readAuth, userFromToken } from '@/utils/token-storage'

const protectedMeta = { requiresAuth: true }
const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/auth/LoginView.vue'), meta: { title: '会员登录', public: true } },
  { path: '/register', name: 'register', component: () => import('@/views/auth/RegisterView.vue'), meta: { title: '注册会员', public: true } },
  { path: '/forgot-password', name: 'forgot-password', component: () => import('@/views/auth/ForgotPasswordView.vue'), meta: { title: '找回密码', public: true } },
  {
    path: '/', component: MemberLayout, redirect: '/home', meta: protectedMeta, children: [
      { path: 'home', name: 'home', component: () => import('@/views/HomeView.vue'), meta: { ...protectedMeta, title: '首页', tab: 'home' } },
      { path: 'health', name: 'health', component: () => import('@/views/health/HealthView.vue'), meta: { ...protectedMeta, title: '健康', tab: 'health' } },
      { path: 'ai', name: 'ai', component: () => import('@/views/ai/AiHomeView.vue'), meta: { ...protectedMeta, title: 'AI 健康助手', tab: 'ai' } },
      { path: 'activities', name: 'activities', component: () => import('@/views/activities/ActivityListView.vue'), meta: { ...protectedMeta, title: '社区活动', tab: 'activities' } },
      { path: 'profile', name: 'profile', component: () => import('@/views/profile/ProfileView.vue'), meta: { ...protectedMeta, title: '我的', tab: 'profile' } },
    ],
  },
  { path: '/profile/edit', name: 'profile-edit', component: () => import('@/views/profile/EditProfileView.vue'), meta: { ...protectedMeta, title: '编辑资料' } },
  { path: '/profile/password', name: 'change-password', component: () => import('@/views/profile/ChangePasswordView.vue'), meta: { ...protectedMeta, title: '修改密码' } },
  { path: '/points', name: 'points', component: () => import('@/views/profile/PointsView.vue'), meta: { ...protectedMeta, title: '我的积分' } },
  { path: '/health/new', name: 'health-new', component: () => import('@/views/health/HealthFormView.vue'), meta: { ...protectedMeta, title: '记录健康数据' } },
  { path: '/health/:id', name: 'health-detail', component: () => import('@/views/health/HealthDetailView.vue'), meta: { ...protectedMeta, title: '健康记录' } },
  { path: '/messages', name: 'messages', component: () => import('@/views/messages/MessageListView.vue'), meta: { ...protectedMeta, title: '站内消息' } },
  { path: '/messages/:id', name: 'message-detail', component: () => import('@/views/messages/MessageDetailView.vue'), meta: { ...protectedMeta, title: '消息详情' } },
  { path: '/activities/mine', name: 'my-activities', component: () => import('@/views/activities/MyActivityView.vue'), meta: { ...protectedMeta, title: '我的活动' } },
  { path: '/activities/:id', name: 'activity-detail', component: () => import('@/views/activities/ActivityDetailView.vue'), meta: { ...protectedMeta, title: '活动详情' } },
  { path: '/packages', name: 'packages', component: () => import('@/views/appointments/PackageListView.vue'), meta: { ...protectedMeta, title: '体检套餐' } },
  { path: '/packages/:id', name: 'package-detail', component: () => import('@/views/appointments/PackageDetailView.vue'), meta: { ...protectedMeta, title: '套餐详情' } },
  { path: '/appointments', name: 'appointments', component: () => import('@/views/appointments/AppointmentListView.vue'), meta: { ...protectedMeta, title: '我的预约' } },
  { path: '/appointments/:id', name: 'appointment-detail', component: () => import('@/views/appointments/AppointmentDetailView.vue'), meta: { ...protectedMeta, title: '预约详情' } },
  { path: '/assessments', name: 'assessments', component: () => import('@/views/assessments/AssessmentListView.vue'), meta: { ...protectedMeta, title: '健康评测' } },
  { path: '/assessments/history', name: 'assessment-history', component: () => import('@/views/assessments/AssessmentHistoryView.vue'), meta: { ...protectedMeta, title: '评测历史' } },
  { path: '/assessments/:id/answer', name: 'assessment-answer', component: () => import('@/views/assessments/AssessmentFormView.vue'), meta: { ...protectedMeta, title: '开始评测' } },
  { path: '/assessment-results/:id', name: 'assessment-result', component: () => import('@/views/assessments/AssessmentResultView.vue'), meta: { ...protectedMeta, title: '评测结果' } },
  { path: '/ai/sessions/:id', name: 'ai-chat', component: () => import('@/views/ai/AiChatView.vue'), meta: { ...protectedMeta, title: 'AI 健康咨询' } },
  { path: '/health-guidance', name: 'health-guidance', component: () => import('@/views/ai/HealthGuidanceListView.vue'), meta: { ...protectedMeta, title: '健康建议' } },
  { path: '/health-guidance/:id', name: 'health-guidance-detail', component: () => import('@/views/ai/HealthGuidanceDetailView.vue'), meta: { ...protectedMeta, title: '健康建议详情' } },
  { path: '/:pathMatch(.*)*', redirect: '/home' },
]

const router = createRouter({ history: createWebHistory(), routes, scrollBehavior: () => ({ top: 0 }) })
router.beforeEach((to) => {
  document.title = `${to.meta.title || '颐养生活'} | ${import.meta.env.VITE_APP_TITLE || '颐养生活'}`
  const auth = readAuth(), user = auth.user || userFromToken(auth.accessToken)
  const memberLoggedIn = Boolean(auth.accessToken && user?.role === 'MEMBER')
  if (to.meta.public) {
    if (to.name === 'login' && memberLoggedIn) return '/home'
    return true
  }
  if (!memberLoggedIn) return { path: '/login', query: { redirect: to.fullPath } }
  return true
})
export default router
