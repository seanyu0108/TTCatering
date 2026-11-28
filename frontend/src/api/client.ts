export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '/api/v1').replace(/\/$/, '')

export const API_ORIGIN = /^https?:\/\//.test(API_BASE_URL)
  ? API_BASE_URL.replace(/\/api\/v1$/, '')
  : ''

interface ApiErrorBody {
  code?: string
  message?: string
}

export class ApiRequestError extends Error {
  constructor(
    message: string,
    readonly statusCode: number,
    readonly code?: string
  ) {
    super(message)
    this.name = 'ApiRequestError'
  }
}

export function resolveImageUrl(path?: string) {
  if (!path) {
    return ''
  }
  if (/^https?:\/\//.test(path)) {
    return path
  }
  if (path.startsWith('/static/')) {
    return path
  }
  return `${API_ORIGIN}${path}`
}

export function request<T>(
  path: string,
  options: {
    method?: UniApp.RequestOptions['method'] | 'PATCH'
    data?: UniApp.RequestOptions['data']
    header?: Record<string, string>
  } = {}
): Promise<T> {
  return new Promise((resolve, reject) => {
    uni.request({
      url: `${API_BASE_URL}${path}`,
      method: (options.method || 'GET') as UniApp.RequestOptions['method'],
      data: options.data,
      header: {
        'Content-Type': 'application/json',
        ...options.header
      },
      success: (response) => {
        if (response.statusCode >= 200 && response.statusCode < 300) {
          resolve(response.data as T)
          return
        }

        const body = response.data as ApiErrorBody
        reject(new ApiRequestError(
          body.message || `请求失败（${response.statusCode}）`,
          response.statusCode,
          body.code
        ))
      },
      fail: (error) => {
        reject(new Error(error.errMsg || '网络连接失败'))
      }
    })
  })
}

