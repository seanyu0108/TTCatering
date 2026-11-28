import { request } from './client'
import type { Coupon } from '@/types/coupon'
import { getCustomerKey } from '@/utils/customer'

export function fetchCoupons() {
  return request<Coupon[]>('/coupons', {
    header: {
      'X-Customer-Key': getCustomerKey()
    }
  })
}

export function claimCoupon(couponId: string) {
  return request<{ claimId: string }>(`/coupons/${encodeURIComponent(couponId)}/claim`, {
    method: 'POST',
    header: {
      'X-Customer-Key': getCustomerKey()
    }
  })
}
