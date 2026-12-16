import { request, type RequestOptions } from './http'
import type {
  ApplicationInput,
  DecisionInput,
  Delivery,
  InterviewInput,
  MatchBreakdown,
  PageQuery,
  PageResult,
  Resume,
} from './types'

export function previewMatchApi(data: ApplicationInput, options?: RequestOptions) {
  return request<MatchBreakdown>({
    url: '/api/matches',
    method: 'POST',
    data,
    ...options,
  })
}

export function createDeliveryApi(data: ApplicationInput, options?: RequestOptions) {
  return request<number>({
    url: '/api/deliveries',
    method: 'POST',
    data,
    ...options,
  })
}

export function listSentDeliveriesApi(params?: PageQuery, options?: RequestOptions) {
  return request<PageResult<Delivery>>({
    url: '/api/deliveries',
    method: 'GET',
    params,
    ...options,
  })
}

export function listReceivedDeliveriesApi(params?: PageQuery, options?: RequestOptions) {
  return request<PageResult<Delivery>>({
    url: '/api/deliveries/received',
    method: 'GET',
    params,
    ...options,
  })
}

export function getSubmittedResumeApi(deliveryId: number, options?: RequestOptions) {
  return request<Resume>({
    url: `/api/deliveries/${deliveryId}/resume`,
    method: 'GET',
    ...options,
  })
}

export function getDeliveryMatchApi(deliveryId: number, options?: RequestOptions) {
  return request<MatchBreakdown>({
    url: `/api/deliveries/${deliveryId}/match`,
    method: 'GET',
    ...options,
  })
}

export function scheduleInterviewApi(
  deliveryId: number,
  data: InterviewInput,
  options?: RequestOptions,
) {
  return request<void>({
    url: `/api/deliveries/${deliveryId}/interview`,
    method: 'POST',
    data,
    ...options,
  })
}

export function decideDeliveryApi(
  deliveryId: number,
  data: DecisionInput,
  options?: RequestOptions,
) {
  return request<void>({
    url: `/api/deliveries/${deliveryId}/decision`,
    method: 'PUT',
    data,
    ...options,
  })
}
