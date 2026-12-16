import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import AppLayout from '@/layouts/AppLayout.vue'
import { useAuthStore } from '@/stores/auth'
import { seekerRoutes } from './modules/seeker'
import { recruiterRoutes } from './modules/recruiter'
import { adminAndMessageRoutes } from './modules/admin'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/LoginView.vue'),
    meta: {
      title: '登录',
      public: true,
    },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/RegisterView.vue'),
    meta: {
      title: '注册求职者账号',
      public: true,
    },
  },
  {
    path: '/',
    component: AppLayout,
    children: [
      {
        path: '',
        name: 'WorkspaceRoot',
        redirect: () => {
          const authStore = useAuthStore()
          return authStore.isAuthenticated ? authStore.defaultHomePath() : '/login'
        },
      },
      ...seekerRoutes,
      ...recruiterRoutes,
      ...adminAndMessageRoutes,
      {
        path: '403',
        name: 'Forbidden',
        component: () => import('@/views/error/ForbiddenView.vue'),
        meta: {
          title: '无访问权限',
        },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/NotFoundView.vue'),
    meta: {
      title: '页面不存在',
      public: true,
    },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

router.beforeEach(async (to) => {
  const authStore = useAuthStore()
  await authStore.ensureInitialized()

  const pageTitle = to.meta?.title as string | undefined
  document.title = pageTitle
    ? `${pageTitle} · Match 招聘系统`
    : 'Match · 简历AI解析与人才匹配招聘系统'

  const isPublic = Boolean(to.meta?.public)

  if (to.path === '/login' || to.path === '/register') {
    if (authStore.isAuthenticated) {
      return authStore.defaultHomePath()
    }
    return true
  }

  if (!isPublic && !authStore.isAuthenticated) {
    return {
      path: '/login',
      query: { redirect: to.fullPath },
    }
  }

  const requiredRoles = (to.meta?.roles as string[] | undefined) ?? []
  if (requiredRoles.length && !authStore.hasAnyRole(requiredRoles)) {
    return '/403'
  }

  return true
})

export default router
