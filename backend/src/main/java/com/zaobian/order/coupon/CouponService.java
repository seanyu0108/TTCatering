package com.zaobian.order.coupon;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zaobian.order.common.ApiException;

@Service
public class CouponService {

    private final CouponRepository couponRepository;

    public CouponService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    @Transactional(readOnly = true)
    public List<CouponView> listForCustomer(String customerKey) {
        return couponRepository.findAvailable(requireCustomerKey(customerKey));
    }

    @Transactional
    public UUID claim(UUID couponId, String customerKey) {
        String safeCustomerKey = requireCustomerKey(customerKey);
        CouponRepository.CouponForClaim coupon =
                couponRepository.findForClaim(true, couponId)
                        .orElseThrow(() -> new ApiException(
                                HttpStatus.NOT_FOUND,
                                "COUPON_NOT_FOUND",
                                "优惠券不存在"
                        ));
        Instant now = Instant.now();
        if (!coupon.active()
                || now.isBefore(coupon.startsAt())
                || now.isAfter(coupon.endsAt())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "COUPON_UNAVAILABLE",
                    "优惠券当前不可领取"
            );
        }

        var existing = couponRepository.findClaimId(couponId, safeCustomerKey);
        if (existing.isPresent()) {
            return existing.get();
        }
        if (coupon.totalQuantity() != null
                && couponRepository.countClaims(couponId) >= coupon.totalQuantity()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "COUPON_SOLD_OUT",
                    "优惠券已经领完了"
            );
        }

        UUID claimId = UUID.randomUUID();
        couponRepository.insertClaim(claimId, couponId, safeCustomerKey);
        return claimId;
    }

    @Transactional
    public AppliedCoupon apply(
            UUID claimId,
            String customerKey,
            int originalFen
    ) {
        String safeCustomerKey = requireCustomerKey(customerKey);
        ClaimedCoupon claim = couponRepository.findClaimForOrder(
                        claimId,
                        safeCustomerKey,
                        true
                )
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "COUPON_NOT_OWNED",
                        "优惠券不存在或不属于当前顾客"
                ));
        Instant now = Instant.now();
        if (!claim.active()
                || claim.usedAt() != null
                || now.isBefore(claim.startsAt())
                || now.isAfter(claim.endsAt())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "COUPON_EXPIRED",
                    "优惠券已使用或已过期"
            );
        }
        if (originalFen < claim.minimumFen()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "COUPON_MINIMUM_NOT_MET",
                    "订单金额未达到优惠券使用门槛"
            );
        }

        int discountFen;
        if (claim.discountType() == CouponDiscountType.FIXED) {
            discountFen = Math.min(originalFen, claim.discountValue());
        } else {
            discountFen = Math.min(
                    originalFen,
                    (int) Math.floor(originalFen * claim.discountValue() / 100.0)
            );
            if (claim.maxDiscountFen() != null) {
                discountFen = Math.min(discountFen, claim.maxDiscountFen());
            }
        }

        return new AppliedCoupon(
                claim.claimId(),
                claim.title(),
                discountFen
        );
    }

    public void markUsed(AppliedCoupon coupon, UUID orderId, Instant usedAt) {
        couponRepository.markUsed(coupon.claimId(), orderId, usedAt);
    }

    @Transactional(readOnly = true)
    public List<CouponView> listAdmin() {
        return couponRepository.findAllAdmin();
    }

    @Transactional
    public CouponView create(CreateCouponRequest request) {
        validate(request);
        UUID id = UUID.randomUUID();
        couponRepository.insert(id, request);
        return couponRepository.findAllAdmin()
                .stream()
                .filter(coupon -> coupon.id().equals(id))
                .findFirst()
                .orElseThrow();
    }

    @Transactional
    public void setActive(UUID id, boolean active) {
        couponRepository.setActive(id, active);
    }

    private void validate(CreateCouponRequest request) {
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "COUPON_DATE_INVALID",
                    "优惠券结束时间必须晚于开始时间"
            );
        }
        if (request.discountType() == CouponDiscountType.PERCENT
                && request.discountValue() >= 100) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "COUPON_DISCOUNT_INVALID",
                    "折扣比例必须小于 100%"
            );
        }
    }

    private String requireCustomerKey(String customerKey) {
        if (customerKey == null
                || !customerKey.matches("^[A-Za-z0-9_-]{8,80}$")) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "CUSTOMER_KEY_REQUIRED",
                    "缺少有效的顾客标识"
            );
        }
        return customerKey;
    }

    public record AppliedCoupon(
            UUID claimId,
            String title,
            int discountFen
    ) {
    }
}
