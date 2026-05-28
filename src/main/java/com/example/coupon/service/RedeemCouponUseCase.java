package com.example.coupon.service;

import com.example.coupon.domain.Coupon;
import com.example.coupon.geo.GeoLocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Application service for the redeem use case. Resolves the caller's country from their IP via the
 * external geolocation provider <em>before</em> delegating to the transactional {@link
 * CouponService}, so the external call never runs inside the database transaction (and never holds
 * a connection open). This keeps the web layer free of orchestration and {@link CouponService} free
 * of web concerns.
 */
@Service
@RequiredArgsConstructor
public class RedeemCouponUseCase {

  private final GeoLocationService geoLocationService;
  private final CouponService couponService;

  public Coupon redeem(String code, String userId, String clientIp) {
    String requestCountry = geoLocationService.resolveCountry(clientIp);
    return couponService.redeem(code, userId, requestCountry);
  }
}
