import type { CompanyState, DeliveryState, JobState } from '@/utils/constants'

/**
 * 后端主键为 19 位雪花 ID，超出 JS 安全整数范围（2^53-1）。
 * 接口层会把超长整数解析为字符串，前端统一用字符串透传，避免精度丢失。
 */
export type Id = string

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

export interface PageQuery {
  current?: number
  size?: number
}

export interface PageResult<T> {
  current: number
  size: number
  total: number
  records: T[]
}

export interface Credentials {
  username: string
  password: string
}

export interface UserProfile {
  id: Id
  username: string
  roles: string[]
  permissions: string[]
}

export interface LoginResult {
  token: string
  tokenType: string
  expiresIn: number
  user: UserProfile
}

export interface Company {
  id: Id
  ownerId: Id
  companyName: string
  creditCode: string
  state: CompanyState
  createdAt: string
}

export interface CompanyRegistrationInput {
  name: string
  creditCode: string
}

export interface Job {
  id: Id
  companyId: Id
  companyName: string
  title: string
  city: string
  details: string
  /** 逗号分隔字符串，例如 "java,redis" */
  skills: string
  state: JobState
  createdAt: string
}

export interface JobPostingInput {
  companyId: Id
  title: string
  city: string
  details: string
  skills: string[]
}

export interface Resume {
  id: Id
  seekerId: Id
  body: string
  /** 逗号分隔字符串 */
  skills: string | null
  education: string | null
}

export interface MatchBreakdown {
  score: number
  matched: string[]
  missing: string[]
}

export interface ApplicationInput {
  jobId: Id
  resumeId: Id
}

export interface Delivery {
  id: Id
  jobId: Id
  title: string
  resumeId: Id
  seekerId: Id
  score: number
  state: DeliveryState
  appliedAt: string
  startsAt: string | null
  place: string | null
}

export interface InterviewInput {
  /** 格式 YYYY-MM-DDTHH:mm:ss，必须为未来时间 */
  startsAt: string
  place: string
}

export interface DecisionInput {
  hired: boolean
}

export interface MessageItem {
  id: Id
  content: string
  /** 0 未读，1 已读 */
  isRead: number
  sentAt: string
}

export interface RbacDictItem {
  id: Id
  code: string
  name: string
}

export interface UserRoles {
  userId: Id
  roleCodes: string[]
}

export interface AdminUser {
  id: Id
  username: string
  status: number
  createdAt: string
  roleCodes: string[]
}

export interface ReviewInput {
  approved: boolean
}

export interface RecruitmentStats {
  companies: number
  jobs: number
  deliveries: number
  interviews: number
}
