import { request, type RequestOptions } from './http'
import type { PageQuery, PageResult, Resume } from './types'

export function createTextResumeApi(text: string, options?: RequestOptions) {
  return request<Resume>({
    url: '/api/resumes',
    method: 'POST',
    data: { text },
    ...options,
  })
}

export function uploadResumeFileApi(file: File, options?: RequestOptions) {
  const formData = new FormData()
  formData.append('file', file)
  return request<Resume>({
    url: '/api/resumes/upload',
    method: 'POST',
    data: formData,
    ...options,
  })
}

export function listMyResumesApi(params?: PageQuery, options?: RequestOptions) {
  return request<PageResult<Resume>>({
    url: '/api/resumes',
    method: 'GET',
    params,
    ...options,
  })
}

export function getResumeDetailApi(id: string, options?: RequestOptions) {
  return request<Resume>({
    url: `/api/resumes/${id}`,
    method: 'GET',
    ...options,
  })
}

/**
 * 分页拉取当前求职者的完整简历列表。
 * 后端 /api/resumes 直接返回 PageResult<Resume>，无需再逐条查详情。
 */
export function listMyResumesWithDetailsApi(
  params?: PageQuery,
  options?: RequestOptions,
): Promise<PageResult<Resume>> {
  return listMyResumesApi(params, options)
}
