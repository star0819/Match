import axios, { type AxiosError, type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import type { ApiResponse } from './types'

export const TOKEN_STORAGE_KEY = 'match_access_token'
export const USER_STORAGE_KEY = 'match_user_profile'
export const UNAUTHORIZED_EVENT = 'match:unauthorized'

export class ApiError extends Error {
  code: number

  constructor(code: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.code = code
  }
}

export interface RequestOptions extends AxiosRequestConfig {
  /** 设为 true 时交由调用方自行提示错误，拦截器不再弹 ElMessage */
  silentError?: boolean
}

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 25000,
})

/**
 * 后端主键为 19 位雪花 ID，超出 JS 安全整数范围（2^53-1），
 * 直接 JSON.parse 会被四舍五入（…401 变成 …400），回传时后端查不到记录，报「记录不存在」。
 * 这里在解析前把超长整数字面量预先转成字符串，保证 ID 精度不丢失。
 */
const BIG_INT_LITERAL = /([:\[,]\s*)(-?\d{16,})(?=\s*[,\]}])/g

http.defaults.transformResponse = [
  (data: unknown) => {
    if (typeof data !== 'string' || !data) {
      return data
    }
    try {
      return JSON.parse(
        data.replace(
          BIG_INT_LITERAL,
          (_match: string, prefix: string, digits: string) => `${prefix}"${digits}"`,
        ),
      )
    } catch {
      return data
    }
  },
]

let lastAuthWarningAt = 0

function fallbackMessage(code: number): string {
  switch (code) {
    case 400:
      return '请求参数或格式不正确'
    case 401:
      return '登录已失效，请重新登录'
    case 403:
      return '无权执行该操作'
    case 404:
      return '请求的资源不存在'
    case 409:
      return '当前状态不允许此操作或数据已存在'
    case 413:
      return '上传文件超出大小限制'
    case 422:
      return '文件内容无法提取或超出字数限制'
    case 502:
      return '外部解析服务调用失败'
    case 503:
      return '相关后端服务暂未就绪或未配置'
    default:
      return code >= 500 ? '服务器内部错误，请稍后重试' : '网络请求失败，请检查后端连接'
  }
}

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY)
  if (token) {
    config.headers.satoken = token
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data as ApiResponse<unknown> | undefined
    if (body && typeof body.code === 'number') {
      if (body.code === 200) {
        return response
      }
      const err = new ApiError(body.code, body.message || fallbackMessage(body.code))
      const cfg = response.config as RequestOptions
      if (!cfg.silentError) {
        ElMessage.error(err.message)
      }
      return Promise.reject(err)
    }
    return response
  },
  (error: AxiosError<ApiResponse<unknown>>) => {
    const cfg = (error.config || {}) as RequestOptions
    const status = error.response?.status ?? error.response?.data?.code ?? 0
    const serverMsg = error.response?.data?.message
    const message = serverMsg && serverMsg.trim() ? serverMsg : fallbackMessage(status)
    const apiErr = new ApiError(status, message)

    const isLoginRequest = cfg.url?.includes('/api/auth/login')
    if (status === 401 && !isLoginRequest) {
      window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT))
      const now = Date.now()
      if (!cfg.silentError && now - lastAuthWarningAt > 2000) {
        lastAuthWarningAt = now
        ElMessage.warning(message)
      }
      return Promise.reject(apiErr)
    }

    if (!cfg.silentError) {
      ElMessage.error(message)
    }
    return Promise.reject(apiErr)
  },
)

export async function request<T>(config: RequestOptions): Promise<T> {
  const response = await http.request<ApiResponse<T>>(config)
  return response.data.data
}

export default http
