import type { CompanyState, DeliveryState, JobState } from '@/utils/constants'

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

export interface PageQuery {
  page?: number
  size?: number
}

export interface PageResult<T> {
  page: number
  size: number
  total: number
  records: T[]
}

export interface Credentials {
  username: string
  password: string
}

export interface UserProfile {
  id: number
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
  id: number
  ownerId: number
  companyName: string
  creditCode: string
  state: CompanyState
}

export interface CompanyRegistrationInput {
  name: string
  creditCode: string
}

export interface Job {
  id: number
  companyId: number
  companyName: string
  title: string
  city: string
  details: string
  /** 逗号分隔字符串，例如 "java,redis" */
  skills: string
  state: JobState
}

export interface JobPostingInput {
  companyId: number
  title: string
  city: string
  details: string
  skills: string[]
}

export interface Resume {
  id: number
  seekerId: number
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
  jobId: number
  resumeId: number
}

export interface Delivery {
  id: number
  jobId: number
  title: string
  resumeId: number
  seekerId: number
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
  id: number
  content: string
  /** 0 未读，1 已读 */
  isRead: number
  sentAt: string
}

export interface RbacDictItem {
  id: number
  code: string
  name: string
}

export interface UserRoles {
  userId: number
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
