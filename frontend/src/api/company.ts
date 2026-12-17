import { request, type RequestOptions } from './http'
import type { Company, CompanyRegistrationInput, PageQuery, PageResult } from './types'

export function createCompanyApi(data: CompanyRegistrationInput, options?: RequestOptions) {
  return request<number>({
    url: '/api/companies',
    method: 'POST',
    data,
    ...options,
  })
}

export function listMyCompaniesApi(params?: PageQuery, options?: RequestOptions) {
  return request<PageResult<Company>>({
    url: '/api/companies',
    method: 'GET',
    params,
    ...options,
  })
}

export function resubmitCompanyApi(
  id: string,
  data: CompanyRegistrationInput,
  options?: RequestOptions,
) {
  return request<void>({
    url: `/api/companies/${id}/resubmit`,
    method: 'PUT',
    data,
    ...options,
  })
}
