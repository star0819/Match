import type { RouteRecordRaw } from 'vue-router'

/**
 * 管理员端与消息通知中心路由（已预留守卫与占位组件，供管理员端与可视化模块负责人直接替换页面实现）
 */
export const adminAndMessageRoutes: RouteRecordRaw[] = [
  {
    path: 'admin/dashboard',
    name: 'AdminDashboard',
    component: () => import('@/views/admin/StatsDashboardView.vue'),
    meta: {
      title: '数据统计看板',
      roles: ['ADMIN'],
    },
  },
  {
    path: 'admin/companies',
    name: 'AdminCompanyAudit',
    component: () => import('@/views/admin/CompanyAuditView.vue'),
    meta: {
      title: '企业认证审核',
      roles: ['ADMIN'],
    },
  },
  {
    path: 'admin/jobs',
    name: 'AdminJobAudit',
    component: () => import('@/views/admin/JobAuditView.vue'),
    meta: {
      title: '职位发布审核',
      roles: ['ADMIN'],
    },
  },
  {
    path: 'admin/rbac',
    name: 'AdminRbacManage',
    component: () => import('@/views/admin/RbacManageView.vue'),
    meta: {
      title: '用户与角色权限管理',
      roles: ['ADMIN'],
    },
  },
  {
    path: 'messages',
    name: 'MessageCenter',
    component: () => import('@/views/message/MessageCenterView.vue'),
    meta: {
      title: '消息通知中心',
    },
  },
]
