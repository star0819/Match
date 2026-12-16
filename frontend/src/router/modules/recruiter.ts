import type { RouteRecordRaw } from 'vue-router'

export const recruiterRoutes: RouteRecordRaw[] = [
  {
    path: 'recruiter/companies',
    name: 'RecruiterCompanies',
    component: () => import('@/views/recruiter/CompanyManageView.vue'),
    meta: {
      title: '企业认证管理',
      roles: ['RECRUITER'],
    },
  },
  {
    path: 'recruiter/jobs',
    name: 'RecruiterJobs',
    component: () => import('@/views/recruiter/JobManageView.vue'),
    meta: {
      title: '职位发布管理',
      roles: ['RECRUITER'],
    },
  },
  {
    path: 'recruiter/deliveries',
    name: 'RecruiterDeliveries',
    component: () => import('@/views/recruiter/CandidateManageView.vue'),
    meta: {
      title: '候选人简历与面试管理',
      roles: ['RECRUITER'],
    },
  },
]
