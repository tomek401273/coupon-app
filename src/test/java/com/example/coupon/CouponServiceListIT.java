package com.example.coupon;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.coupon.domain.Coupon;
import com.example.coupon.service.CouponService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

/**
 * Integration tests for {@link CouponService#listCoupons} against a real PostgreSQL: a null or
 * blank country must bypass the filter and return every coupon, regardless of its country.
 */
class CouponServiceListIT extends AbstractIntegrationTest {

  @Autowired private CouponService couponService;

  @Test
  void shouldReturnAllCouponsWhenCountryIsNull() {
    seedCouponsInMultipleCountries();

    Page<Coupon> page = couponService.listCoupons(null, PageRequest.of(0, 10));

    assertThat(page.getTotalElements()).isEqualTo(3);
    assertThat(page.getContent())
        .extracting(Coupon::getCountry)
        .containsExactlyInAnyOrder("PL", "PL", "DE");
  }

  @Test
  void shouldReturnAllCouponsWhenCountryIsBlank() {
    seedCouponsInMultipleCountries();

    Page<Coupon> page = couponService.listCoupons("   ", PageRequest.of(0, 10));

    assertThat(page.getTotalElements()).isEqualTo(3);
    assertThat(page.getContent())
        .extracting(Coupon::getCountry)
        .containsExactlyInAnyOrder("PL", "PL", "DE");
  }

  private void seedCouponsInMultipleCountries() {
    couponService.createCoupon("PL-1", "PL", 5);
    couponService.createCoupon("PL-2", "PL", 5);
    couponService.createCoupon("DE-1", "DE", 5);
  }
}
