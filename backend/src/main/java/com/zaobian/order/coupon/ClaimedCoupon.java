package com.zaobian.order.coupon;

import java.time.Instant;
import java.util.UUID;

record ClaimedCoupon(
        UUID claimId,
        UUID couponId,
        String title,
        CouponDiscountType discountType,
        int discountValue,
        Integer maxDiscountFen,
        int minimumFen,
        Instant startsAt,
        Instant endsAt,
        boolean active,
        Instant usedAt
) {
}
