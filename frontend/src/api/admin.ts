import { request, type RequestOptions } from './http'
import type {
  AdminUser,
  Company,
  Job,
  PageQuery,
  PageResult,
  RbacDictItem,
  RecruitmentStats,
  ReviewInput,
  UserRoles,
} from './types'

/**
 * 管理端 API 预留模块（供管理员端与数据看板直接调用）
 */

export function listAdminCompaniesApi(params?: PageQuery, options?: RequestOptions) {
  return request<PageResult<Company>>({
    url: '/api/admin/companies',
    method: 'GET',
    params,
    ...options,
  })
}

export function reviewCompanyApi(id: string, data: ReviewInput, options?: RequestOptions) {
  return request<void>({
    url: `/api/admin/companies/${id}/review`,
    method: 'PUT',
    data,
    ...options,
  })
}

export function listAdminJobsApi(params?: PageQuery, options?: RequestOptions) {
  return request<PageResult<Job>>({
    url: '/api/admin/jobs',
    method: 'GET',
    params,
    ...options,
  })
}

export function reviewJobApi(id: string, data: ReviewInput, options?: RequestOptions) {
  return request<void>({
    url: `/api/admin/jobs/${id}/review`,
    method: 'PUT',
    data,
    ...options,
  })
}

export function listRolesDictApi(options?: RequestOptions) {
  return request<RbacDictItem[]>({
    url: '/api/admin/roles',
    method: 'GET',
    ...options,
  })
}

export function listPermissionsDictApi(options?: RequestOptions) {
  return request<RbacDictItem[]>({
    url: '/api/admin/permissions',
    method: 'GET',
    ...options,
  })
}

export function getUserRolesApi(userId: string, options?: RequestOptions) {
  return request<UserRoles>({
    url: `/api/admin/users/${userId}/roles`,
    method: 'GET',
    ...options,
  })
}

export function listAdminUsersApi(options?: RequestOptions) {
  return request<AdminUser[]>({
    url: '/api/admin/users',
    method: 'GET',
    ...options,
  })
}

export function replaceUserRolesApi(
  userId: string,
  roleCodes: string[],
  options?: RequestOptions,
) {
  return request<UserRoles>({
    url: `/api/admin/users/${userId}/roles`,
    method: 'PUT',
    data: { roleCodes },
    ...options,
  })
}

export function getRecruitmentStatsApi(options?: RequestOptions) {
  return request<RecruitmentStats>({
    url: '/api/admin/recruitment/stats',
    method: 'GET',
    ...options,
  })
}
