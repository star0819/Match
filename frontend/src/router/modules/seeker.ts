import type { RouteRecordRaw } from 'vue-router'

export const seekerRoutes: RouteRecordRaw[] = [
  {
    path: 'seeker/jobs',
    name: 'SeekerJobSearch',
    component: () => import('@/views/seeker/JobSearchView.vue'),
    meta: {
      title: '职位搜索广场',
      roles: ['JOB_SEEKER'],
    },
  },
  {
    path: 'seeker/jobs/:id',
    name: 'SeekerJobDetail',
    component: () => import('@/views/seeker/JobDetailView.vue'),
    meta: {
      title: '职位详情与匹配投递',
      roles: ['JOB_SEEKER'],
    },
  },
  {
    path: 'seeker/resumes',
    name: 'SeekerResumes',
    component: () => import('@/views/seeker/ResumeManageView.vue'),
    meta: {
      title: '我的简历中心',
      roles: ['JOB_SEEKER'],
    },
  },
  {
    path: 'seeker/deliveries',
    name: 'SeekerDeliveries',
    component: () => import('@/views/seeker/DeliveryProgressView.vue'),
    meta: {
      title: '投递与面试进度',
      roles: ['JOB_SEEKER'],
    },
  },
]
