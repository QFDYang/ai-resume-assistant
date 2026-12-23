import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/Login.vue'),
      meta: { requiresAuth: false, title: '登录' }
    },
    {
      path: '/',
      component: () => import('@/views/Layout.vue'),
      meta: { requiresAuth: true },
      children: [
        { path: '', redirect: '/dashboard' },
        {
          path: 'dashboard',
          name: 'Dashboard',
          component: () => import('@/views/Dashboard.vue'),
          meta: { breadcrumb: [{ title: '求职工作台' }], title: '求职工作台' }
        },
        {
          path: 'resumes',
          name: 'ResumeList',
          component: () => import('@/views/ResumeList.vue'),
          meta: { breadcrumb: [{ title: '简历管理' }], title: '简历管理' }
        },
        {
          path: 'resumes/:id',
          name: 'ResumeDetail',
          component: () => import('@/views/ResumeDetail.vue'),
          meta: { breadcrumb: [{ title: '简历管理', path: '/resumes' }, { title: '简历详情' }], title: '简历详情' }
        },
        {
          path: 'resumes/:rid/targets',
          name: 'TargetList',
          component: () => import('@/views/TargetList.vue'),
          meta: { breadcrumb: [{ title: '简历管理', path: '/resumes' }, { title: '目标职位' }], title: '目标职位' }
        },
        {
          path: 'reports/:id',
          name: 'ReportDetail',
          component: () => import('@/views/ReportDetail.vue'),
          meta: { breadcrumb: [{ title: '评估报告' }], title: '评估报告' }
        },
        {
          path: 'interviews/:id',
          name: 'Interview',
          component: () => import('@/views/Interview.vue'),
          meta: { breadcrumb: [{ title: '模拟面试' }], title: '模拟面试' }
        },
        {
          path: 'kb',
          name: 'KnowledgeBase',
          component: () => import('@/views/KnowledgeBase.vue'),
          meta: { breadcrumb: [{ title: '知识库' }], title: '知识库' }
        },
        {
          path: 'settings',
          name: 'Settings',
          component: () => import('@/views/Settings.vue'),
          meta: { breadcrumb: [{ title: 'API配置' }], title: 'API配置' }
        },
        {
          path: 'usage',
          name: 'Usage',
          component: () => import('@/views/Usage.vue'),
          meta: { requiresAdmin: true, breadcrumb: [{ title: '用量统计' }], title: '用量统计' }
        }
      ]
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'NotFound',
      component: () => import('@/views/NotFound.vue'),
      meta: { requiresAuth: false, title: '页面不存在' }
    }
  ]
})

router.beforeEach((to, _from, next) => {
  const userStore = useUserStore()
  if (to.meta.title) {
    document.title = `${to.meta.title} - AI简历助手`
  }
  if (to.meta.requiresAuth === false) {
    if (userStore.token && to.name === 'Login') {
      next('/dashboard')
      return
    }
    next()
    return
  }
  if (!userStore.token) {
    next('/login')
    return
  }
  if (to.meta.requiresAdmin && userStore.userInfo?.role !== 'ADMIN') {
    ElMessage.error('无权限访问')
    next('/dashboard')
    return
  }
  next()
})

export default router