export type CouponDiscountType = 'FIXED' | 'PERCENT'

export interface Coupon {
  id: string
  title: string
  description: string
  discountType: CouponDiscountType
  discountValue: number
  maxDiscountFen?: number
  minimumFen: number
  totalQuantity?: number
  claimedCount: number
  remainingQuantity?: number
  startsAt: string
  endsAt: string
  active: boolean
  claimId?: string
  claimed: boolean
  usedAt?: string
}
