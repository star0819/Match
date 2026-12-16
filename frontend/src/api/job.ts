import { request, type RequestOptions } from './http'
import type { Job, JobPostingInput, PageQuery, PageResult } from './types'

export interface JobSearchQuery extends PageQuery {
  keyword?: string
}

export function searchOpenJobsApi(params?: JobSearchQuery, options?: RequestOptions) {
  return request<PageResult<Job>>({
    url: '/api/jobs',
    method: 'GET',
    params,
    ...options,
  })
}

export function getJobDetailApi(id: number, options?: RequestOptions) {
  return request<Job>({
    url: `/api/jobs/${id}`,
    method: 'GET',
    ...options,
  })
}

export function listMyJobsApi(params?: PageQuery, options?: RequestOptions) {
  return request<PageResult<Job>>({
    url: '/api/jobs/mine',
    method: 'GET',
    params,
    ...options,
  })
}

export function createJobApi(data: JobPostingInput, options?: RequestOptions) {
  return request<number>({
    url: '/api/jobs',
    method: 'POST',
    data,
    ...options,
  })
}

export function resubmitJobApi(id: number, data: JobPostingInput, options?: RequestOptions) {
  return request<void>({
    url: `/api/jobs/${id}/resubmit`,
    method: 'PUT',
    data,
    ...options,
  })
}

export function closeJobApi(id: number, options?: RequestOptions) {
  return request<void>({
    url: `/api/jobs/${id}/close`,
    method: 'PUT',
    ...options,
  })
}
