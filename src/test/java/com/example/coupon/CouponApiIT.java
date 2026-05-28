package com.example.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.example.coupon.api.dto.CouponResponse;
import com.example.coupon.api.dto.CreateCouponRequest;
import com.example.coupon.api.dto.RedeemRequest;
import com.example.coupon.api.dto.RedemptionResponse;
import com.example.coupon.geo.GeoLocationService;
import com.example.coupon.repository.CouponRedemptionRepository;
import com.example.coupon.repository.CouponRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class CouponApiIT extends AbstractIntegrationTest {

  @Autowired private TestRestTemplate rest;
  @Autowired private CouponRepository couponRepository;
  @Autowired private CouponRedemptionRepository redemptionRepository;

  @MockitoBean private GeoLocationService geoLocationService;

  @BeforeEach
  void setUp() {
    when(geoLocationService.resolveCountry(anyString())).thenReturn("PL");
  }

  @Test
  void shouldCreateCouponAndReturnCreated() {
    ResponseEntity<CouponResponse> response = createCoupon("WIOSNA", "PL", 5);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCode()).isEqualTo("WIOSNA");
    assertThat(response.getBody().getCountry()).isEqualTo("PL");
    assertThat(response.getBody().getMaxUses()).isEqualTo(5);
    assertThat(response.getBody().getCurrentUses()).isZero();
    assertThat(response.getBody().getCreatedAt()).isNotNull();
    assertThat(response.getHeaders().getLocation()).isNotNull();

    var persisted = couponRepository.findByCodeIgnoreCase("WIOSNA").orElseThrow();
    assertThat(persisted.getCountry()).isEqualTo("PL");
    assertThat(persisted.getMaxUses()).isEqualTo(5);
    assertThat(persisted.getCurrentUses()).isZero();
  }

  @Test
  void shouldRejectDuplicateCodeIgnoringCase() {
    assertThat(createCoupon("WIOSNA", "PL", 5).getStatusCode()).isEqualTo(HttpStatus.CREATED);

    ResponseEntity<String> duplicate =
        rest.postForEntity(
            "/api/v1/coupons", new CreateCouponRequest("wiosna", "PL", 3), String.class);

    assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(duplicate.getBody()).contains("DUPLICATE_CODE");

    assertThat(couponRepository.count()).isEqualTo(1);
  }

  @Test
  void shouldRedeemCouponLookingUpCodeIgnoringCase() {
    createCoupon("WIOSNA", "PL", 5);

    ResponseEntity<RedemptionResponse> response = redeem("wiosna", "user-1");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().getCurrentUses()).isEqualTo(1);
    assertThat(response.getBody().getRemainingUses()).isEqualTo(4);

    var couponId = couponRepository.findByCodeIgnoreCase("WIOSNA").orElseThrow().getId();
    assertThat(redemptionRepository.existsByCouponIdAndUserId(couponId, "user-1")).isTrue();
  }

  @Test
  void shouldListCouponsFilteredByCountryWithPagination() {
    createCoupon("PL-1", "PL", 5);
    createCoupon("PL-2", "PL", 5);
    createCoupon("DE-1", "DE", 5);

    ResponseEntity<String> response =
        rest.getForEntity("/api/v1/coupons?country=PL&page=0&size=1", String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody())
        .contains("\"totalElements\":2", "\"totalPages\":2", "\"size\":1");

    assertThat(couponRepository.count()).isEqualTo(3);
  }

  @Test
  void shouldReturnNotFoundForUnknownCode() {
    ResponseEntity<String> response = redeemRaw("DOES-NOT-EXIST", "user-1");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(response.getBody()).contains("COUPON_NOT_FOUND");

    assertThat(redemptionRepository.count()).isZero();
  }

  @Test
  void shouldRejectRedemptionFromDisallowedCountry() {
    createCoupon("WIOSNA", "PL", 5);
    when(geoLocationService.resolveCountry(anyString())).thenReturn("DE");

    ResponseEntity<String> response = redeemRaw("WIOSNA", "user-1");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    assertThat(response.getBody()).contains("COUNTRY_NOT_ALLOWED");

    var coupon = couponRepository.findByCodeIgnoreCase("WIOSNA").orElseThrow();
    assertThat(coupon.getCurrentUses()).isZero();
    assertThat(redemptionRepository.existsByCouponIdAndUserId(coupon.getId(), "user-1")).isFalse();
  }

  @Test
  void shouldRejectRedemptionWhenExhausted() {
    createCoupon("WIOSNA", "PL", 1);
    assertThat(redeem("WIOSNA", "user-1").getStatusCode()).isEqualTo(HttpStatus.OK);

    ResponseEntity<String> response = redeemRaw("WIOSNA", "user-2");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody()).contains("COUPON_EXHAUSTED");

    var coupon = couponRepository.findByCodeIgnoreCase("WIOSNA").orElseThrow();
    assertThat(coupon.getCurrentUses()).isEqualTo(1);
    assertThat(redemptionRepository.existsByCouponIdAndUserId(coupon.getId(), "user-2")).isFalse();
  }

  @Test
  void shouldRejectSecondRedemptionBySameUser() {
    createCoupon("WIOSNA", "PL", 5);
    assertThat(redeem("WIOSNA", "user-1").getStatusCode()).isEqualTo(HttpStatus.OK);

    ResponseEntity<String> response = redeemRaw("WIOSNA", "user-1");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody()).contains("COUPON_ALREADY_USED");

    var coupon = couponRepository.findByCodeIgnoreCase("WIOSNA").orElseThrow();
    assertThat(coupon.getCurrentUses()).isEqualTo(1);
    assertThat(redemptionRepository.count()).isEqualTo(1);
  }

  private ResponseEntity<CouponResponse> createCoupon(String code, String country, int maxUses) {
    return rest.postForEntity(
        "/api/v1/coupons", new CreateCouponRequest(code, country, maxUses), CouponResponse.class);
  }

  private ResponseEntity<RedemptionResponse> redeem(String code, String userId) {
    return rest.postForEntity(
        "/api/v1/coupons/{code}/redemptions",
        new RedeemRequest(userId),
        RedemptionResponse.class,
        code);
  }

  private ResponseEntity<String> redeemRaw(String code, String userId) {
    return rest.postForEntity(
        "/api/v1/coupons/{code}/redemptions", new RedeemRequest(userId), String.class, code);
  }
}
