package com.zaobian.order.coupon;

import java.time.Instant;
import java.util.UUID;

public record CouponView(
        UUID id,
        String title,
        String description,
        CouponDiscountType discountType,
        int discountValue,
        Integer maxDiscountFen,
        int minimumFen,
        Integer totalQuantity,
        int claimedCount,
        Integer remainingQuantity,
        Instant startsAt,
        Instant endsAt,
        boolean active,
        UUID claimId,
        boolean claimed,
        Instant usedAt
) {
}
