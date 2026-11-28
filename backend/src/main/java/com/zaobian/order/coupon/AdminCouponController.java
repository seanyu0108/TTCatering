package com.zaobian.order.coupon;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/coupons")
public class AdminCouponController {

    private final CouponService couponService;

    public AdminCouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @GetMapping
    public List<CouponView> list() {
        return couponService.listAdmin();
    }

    @PostMapping
    public CouponView create(@Valid @RequestBody CreateCouponRequest request) {
        return couponService.create(request);
    }

    @PatchMapping("/{id}/status")
    public void setActive(
            @PathVariable UUID id,
            @RequestBody CouponStatusRequest request
    ) {
        couponService.setActive(id, request.active());
    }

    public record CouponStatusRequest(boolean active) {
    }
}
