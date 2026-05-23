package com.example.coupon.api.dto;

import com.example.coupon.domain.Coupon;

public record RedemptionResponse(
    String code, String userId, String country, int currentUses, int maxUses, int remainingUses) {

  public static RedemptionResponse of(Coupon coupon, String userId) {
    return new RedemptionResponse(
        coupon.getCode(),
        userId,
        coupon.getCountry(),
        coupon.getCurrentUses(),
        coupon.getMaxUses(),
        coupon.getMaxUses() - coupon.getCurrentUses());
  }
}
