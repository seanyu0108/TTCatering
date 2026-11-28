import {
  API_BASE_URL,
  ApiRequestError,
  request
} from './client'
import type { AdminMenuCategory, AdminMenuItem } from '@/types/menu'
import type { Coupon, CouponDiscountType } from '@/types/coupon'

const ADMIN_TOKEN_KEY = 'scan_order_admin_token'
const ADMIN_NAME_KEY = 'scan_order_admin_name'

interface LoginResponse {
  token: string
  username: string
  displayName: string
  expiresAt: string
}

export interface AdminSessionInfo {
  username: string
  displayName: string
  expiresAt: string
}

export function getAdminToken() {
  return uni.getStorageSync(ADMIN_TOKEN_KEY) as string
}

export function getAdminSession(): AdminSessionInfo | null {
  const token = getAdminToken()
  const displayName = uni.getStorageSync(ADMIN_NAME_KEY) as string
  const expiresAt = uni.getStorageSync(`${ADMIN_TOKEN_KEY}_expires`) as string
  if (!token || !displayName || !expiresAt || Date.parse(expiresAt) <= Date.now()) {
    clearAdminSession()
    return null
  }
  return { username: '', displayName, expiresAt }
}

export function clearAdminSession() {
  uni.removeStorageSync(ADMIN_TOKEN_KEY)
  uni.removeStorageSync(ADMIN_NAME_KEY)
  uni.removeStorageSync(`${ADMIN_TOKEN_KEY}_expires`)
}

export async function loginAdmin(username: string, password: string) {
  const session = await request<LoginResponse>('/admin/auth/login', {
    method: 'POST',
    data: { username, password }
  })
  uni.setStorageSync(ADMIN_TOKEN_KEY, session.token)
  uni.setStorageSync(ADMIN_NAME_KEY, session.displayName)
  uni.setStorageSync(`${ADMIN_TOKEN_KEY}_expires`, session.expiresAt)
  return session
}

export function fetchAdminMenu() {
  return adminRequest<AdminMenuCategory[]>('/admin/menu')
}

export function updateAdminMenuItem(
  id: string,
  data: {
    name: string
    description: string
    priceFen: number
    active: boolean
  }
) {
  return adminRequest<AdminMenuItem>(`/admin/menu/items/${encodeURIComponent(id)}`, {
    method: 'PATCH',
    data
  })
}

export function resetAdminMenuImage(id: string) {
  return adminRequest<{ imageUrl: string }>(
    `/admin/menu/items/${encodeURIComponent(id)}/image`,
    { method: 'DELETE' }
  )
}

export function fetchAdminCoupons() {
  return adminRequest<Coupon[]>('/admin/coupons')
}

export function createAdminCoupon(data: {
  title: string
  description: string
  discountType: CouponDiscountType
  discountValue: number
  maxDiscountFen?: number
  minimumFen: number
  totalQuantity?: number
  startsAt: string
  endsAt: string
  active: boolean
}) {
  return adminRequest<Coupon>('/admin/coupons', {
    method: 'POST',
    data
  })
}

export function setAdminCouponActive(id: string, active: boolean) {
  return adminRequest<void>(`/admin/coupons/${encodeURIComponent(id)}/status`, {
    method: 'PATCH',
    data: { active }
  })
}

export function uploadAdminMenuImage(
  id: string,
  filePath: string
): Promise<{ imageUrl: string }> {
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: `${API_BASE_URL}/admin/menu/items/${encodeURIComponent(id)}/image`,
      filePath,
      name: 'file',
      header: authHeader(),
      success: (response) => {
        if (response.statusCode >= 200 && response.statusCode < 300) {
          try {
            resolve(JSON.parse(response.data) as { imageUrl: string })
          } catch {
            reject(new Error('图片上传结果无法解析'))
          }
          return
        }
        reject(new ApiRequestError(
          parseUploadError(response.data),
          response.statusCode
        ))
      },
      fail: (error) => reject(new Error(error.errMsg || '图片上传失败'))
    })
  })
}

function adminRequest<T>(
  path: string,
  options: {
    method?: UniApp.RequestOptions['method'] | 'PATCH'
    data?: UniApp.RequestOptions['data']
  } = {}
) {
  return request<T>(path, {
    ...options,
    header: authHeader()
  }).catch((error: unknown) => {
    if (error instanceof ApiRequestError && error.statusCode === 401) {
      clearAdminSession()
    }
    throw error
  })
}

function authHeader() {
  const token = getAdminToken()
  const header: Record<string, string> = {}
  if (token) {
    header.Authorization = `Bearer ${token}`
  }
  return header
}

function parseUploadError(body: string) {
  try {
    return (JSON.parse(body) as { message?: string }).message || '图片上传失败'
  } catch {
    return body || '图片上传失败'
  }
}
