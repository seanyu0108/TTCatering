package com.zaobian.order.coupon;

import java.time.Instant;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCouponRequest(
        @NotBlank @Size(max = 80) String title,
        @Size(max = 180) String description,
        @NotNull CouponDiscountType discountType,
        @Min(1) @Max(10_000_000) int discountValue,
        @Min(1) Integer maxDiscountFen,
        @Min(0) int minimumFen,
        @Min(1) Integer totalQuantity,
        @NotNull Instant startsAt,
        @NotNull Instant endsAt,
        boolean active
) {
}
