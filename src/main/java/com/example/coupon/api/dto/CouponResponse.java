package com.example.coupon.api.dto;

import com.example.coupon.domain.Coupon;
import java.time.Instant;

public record CouponResponse(
    Long id, String code, String country, int maxUses, int currentUses, Instant createdAt) {

  public static CouponResponse from(Coupon coupon) {
    return new CouponResponse(
        coupon.getId(),
        coupon.getCode(),
        coupon.getCountry(),
        coupon.getMaxUses(),
        coupon.getCurrentUses(),
        coupon.getCreatedAt());
  }
}
