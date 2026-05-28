package com.example.coupon.api;

import com.example.coupon.api.dto.CouponPageResponse;
import com.example.coupon.api.dto.CouponResponse;
import com.example.coupon.api.dto.RedemptionResponse;
import com.example.coupon.domain.Coupon;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Maps domain {@link Coupon} objects to the API DTOs generated from the OpenAPI contract. The
 * generated DTOs are plain data holders with no logic, so the domain-to-DTO translation that used
 * to live in static factory methods on the records lives here instead.
 */
final class CouponDtoMapper {

  private CouponDtoMapper() {}

  static CouponResponse toCouponResponse(Coupon coupon) {
    return new CouponResponse()
        .id(coupon.getId())
        .code(coupon.getCode())
        .country(coupon.getCountry())
        .maxUses(coupon.getMaxUses())
        .currentUses(coupon.getCurrentUses())
        .createdAt(
            coupon.getCreatedAt() == null ? null : coupon.getCreatedAt().atOffset(ZoneOffset.UTC));
  }

  static RedemptionResponse toRedemptionResponse(Coupon coupon, String userId) {
    return new RedemptionResponse()
        .code(coupon.getCode())
        .userId(userId)
        .country(coupon.getCountry())
        .currentUses(coupon.getCurrentUses())
        .maxUses(coupon.getMaxUses())
        .remainingUses(coupon.getMaxUses() - coupon.getCurrentUses());
  }

  static CouponPageResponse toCouponPageResponse(Page<Coupon> page) {
    List<CouponResponse> content =
        page.getContent().stream().map(CouponDtoMapper::toCouponResponse).toList();
    return new CouponPageResponse()
        .content(content)
        .page(page.getNumber())
        .size(page.getSize())
        .totalElements(page.getTotalElements())
        .totalPages(page.getTotalPages());
  }
}
