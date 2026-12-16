import { request, type RequestOptions } from './http'
import type { Credentials, LoginResult, UserProfile } from './types'

export function registerApi(data: Credentials, options?: RequestOptions) {
  return request<UserProfile>({
    url: '/api/auth/register',
    method: 'POST',
    data,
    ...options,
  })
}

export function loginApi(data: Credentials, options?: RequestOptions) {
  return request<LoginResult>({
    url: '/api/auth/login',
    method: 'POST',
    data,
    ...options,
  })
}

export function fetchMeApi(options?: RequestOptions) {
  return request<UserProfile>({
    url: '/api/auth/me',
    method: 'GET',
    ...options,
  })
}

export function logoutApi(options?: RequestOptions) {
  return request<void>({
    url: '/api/auth/logout',
    method: 'POST',
    ...options,
  })
}
