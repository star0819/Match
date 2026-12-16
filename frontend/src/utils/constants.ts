export type RoleCode = 'ADMIN' | 'RECRUITER' | 'JOB_SEEKER'

export const ROLE_LABELS: Record<string, string> = {
  ADMIN: '管理员',
  RECRUITER: '招聘者',
  JOB_SEEKER: '求职者',
}

export const ROLE_TAG_TYPES: Record<string, 'danger' | 'warning' | 'success' | 'info'> = {
  ADMIN: 'danger',
  RECRUITER: 'warning',
  JOB_SEEKER: 'success',
}

export type CompanyState = 'PENDING' | 'APPROVED' | 'REJECTED'
export type JobState = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CLOSED'
export type DeliveryState = 'SUBMITTED' | 'INTERVIEW' | 'HIRED' | 'REJECTED'

export interface StatusMeta {
  label: string
  type: 'primary' | 'success' | 'warning' | 'danger' | 'info'
}

export const COMPANY_STATE_MAP: Record<CompanyState, StatusMeta> = {
  PENDING: { label: '待审核', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
}

export const JOB_STATE_MAP: Record<JobState, StatusMeta> = {
  PENDING: { label: '待审核', type: 'warning' },
  APPROVED: { label: '招聘中', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  CLOSED: { label: '已关闭', type: 'info' },
}

export const DELIVERY_STATE_MAP: Record<DeliveryState, StatusMeta> = {
  SUBMITTED: { label: '已投递', type: 'primary' },
  INTERVIEW: { label: '面试中', type: 'warning' },
  HIRED: { label: '已录用', type: 'success' },
  REJECTED: { label: '未通过', type: 'danger' },
}

export const RECOMMENDED_SKILLS = [
  'Java',
  'Spring Boot',
  'MyBatis-Plus',
  'Oracle',
  'Redis',
  'Vue 3',
  'TypeScript',
  'JavaScript',
  'Python',
  'MySQL',
  'Docker',
  'Linux',
  'Kubernetes',
  'Go',
  'React',
]

export const POPULAR_CITIES = ['北京', '上海', '杭州', '深圳', '广州', '成都', '武汉', '南京']

export const USERNAME_PATTERN = /^[a-zA-Z0-9][a-zA-Z0-9._-]{2,63}$/
export const CREDIT_CODE_PATTERN = /^[0-9A-Z]{18}$/
