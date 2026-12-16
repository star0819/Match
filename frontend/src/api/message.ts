import { request, type RequestOptions } from './http'
import type { MessageItem, PageQuery, PageResult } from './types'

export function listMessagesApi(params?: PageQuery, options?: RequestOptions) {
  return request<PageResult<MessageItem>>({
    url: '/api/messages',
    method: 'GET',
    params,
    ...options,
  })
}

export function markMessageReadApi(id: number, options?: RequestOptions) {
  return request<void>({
    url: `/api/messages/${id}/read`,
    method: 'PUT',
    ...options,
  })
}
