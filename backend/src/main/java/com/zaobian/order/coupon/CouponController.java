package com.zaobian.order.coupon;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/coupons")
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @GetMapping
    public List<CouponView> list(
            @RequestHeader("X-Customer-Key") String customerKey
    ) {
        return couponService.listForCustomer(customerKey);
    }

    @PostMapping("/{id}/claim")
    public ClaimResponse claim(
            @PathVariable UUID id,
            @RequestHeader("X-Customer-Key") String customerKey
    ) {
        return new ClaimResponse(couponService.claim(id, customerKey));
    }

    public record ClaimResponse(UUID claimId) {
    }
}
