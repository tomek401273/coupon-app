package com.example.coupon.service;

import com.example.coupon.domain.Coupon;
import com.example.coupon.domain.CouponRedemption;
import com.example.coupon.domain.exception.CountryNotAllowedException;
import com.example.coupon.domain.exception.CouponAlreadyUsedException;
import com.example.coupon.domain.exception.CouponExhaustedException;
import com.example.coupon.domain.exception.CouponNotFoundException;
import com.example.coupon.domain.exception.DuplicateCouponCodeException;
import com.example.coupon.geo.GeoLocationService;
import com.example.coupon.repository.CouponRedemptionRepository;
import com.example.coupon.repository.CouponRepository;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CouponService {

  private final CouponRepository couponRepository;
  private final CouponRedemptionRepository redemptionRepository;
  private final GeoLocationService geoLocationService;

  public CouponService(
      CouponRepository couponRepository,
      CouponRedemptionRepository redemptionRepository,
      GeoLocationService geoLocationService) {
    this.couponRepository = couponRepository;
    this.redemptionRepository = redemptionRepository;
    this.geoLocationService = geoLocationService;
  }

  @Transactional
  public Coupon createCoupon(String code, String country, int maxUses) {
    Coupon coupon = new Coupon(code, normalizeCountry(country), maxUses);
    try {
      return couponRepository.saveAndFlush(coupon);
    } catch (DataIntegrityViolationException ex) {
      // The only unique constraint on coupons is the case-insensitive code index.
      throw new DuplicateCouponCodeException(code);
    }
  }

  /**
   * Registers one usage of a coupon by a user. Ordered so that all-or-nothing semantics hold: the
   * per-user redemption row and the usage-counter increment are committed together, or not at all.
   */
  @Transactional
  public Coupon redeem(String code, String userId, String clientIp) {
    Coupon coupon =
        couponRepository
            .findByCodeIgnoreCase(code)
            .orElseThrow(() -> new CouponNotFoundException(code));

    String requestCountry = normalizeCountry(geoLocationService.resolveCountry(clientIp));
    if (!coupon.getCountry().equals(requestCountry)) {
      throw new CountryNotAllowedException(coupon.getCountry(), requestCountry);
    }

    recordRedemption(coupon, userId, requestCountry);

    if (couponRepository.incrementUsageIfAvailable(coupon.getId()) == 0) {
      // Rolls back the redemption row inserted above, keeping the counter and
      // redemption rows consistent.
      throw new CouponExhaustedException(code);
    }

    return couponRepository
        .findById(coupon.getId())
        .orElseThrow(() -> new CouponNotFoundException(code));
  }

  private void recordRedemption(Coupon coupon, String userId, String country) {
    try {
      redemptionRepository.saveAndFlush(new CouponRedemption(coupon.getId(), userId, country));
    } catch (DataIntegrityViolationException ex) {
      // The only unique constraint on coupon_redemptions is (coupon_id, user_id).
      throw new CouponAlreadyUsedException(coupon.getCode(), userId);
    }
  }

  private static String normalizeCountry(String country) {
    return country == null ? null : country.trim().toUpperCase(Locale.ROOT);
  }
}
