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

export function listMyResumeIdsApi(params?: PageQuery, options?: RequestOptions) {
  return request<PageResult<number>>({
    url: '/api/resumes',
    method: 'GET',
    params,
    ...options,
  })
}

export function getResumeDetailApi(id: number, options?: RequestOptions) {
  return request<Resume>({
    url: `/api/resumes/${id}`,
    method: 'GET',
    ...options,
  })
}

/**
 * 并发拉取分页简历 ID 对应的完整简历详情列表（保持原排序）
 */
export async function listMyResumesWithDetailsApi(
  params?: PageQuery,
  options?: RequestOptions,
): Promise<PageResult<Resume>> {
  const idPage = await listMyResumeIdsApi(params, options)
  if (!idPage.records.length) {
    return {
      page: idPage.page,
      size: idPage.size,
      total: idPage.total,
      records: [],
    }
  }
  const details = await Promise.all(
    idPage.records.map((id) => getResumeDetailApi(id, options)),
  )
  return {
    page: idPage.page,
    size: idPage.size,
    total: idPage.total,
    records: details,
  }
}
