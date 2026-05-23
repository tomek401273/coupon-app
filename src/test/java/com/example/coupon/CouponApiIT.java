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
    redemptionRepository.deleteAll();
    couponRepository.deleteAll();
    when(geoLocationService.resolveCountry(anyString())).thenReturn("PL");
  }

  @Test
  void shouldCreateCouponAndReturnCreated() {
    ResponseEntity<CouponResponse> response = createCoupon("WIOSNA", "PL", 5);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo("WIOSNA");
    assertThat(response.getBody().country()).isEqualTo("PL");
    assertThat(response.getBody().maxUses()).isEqualTo(5);
    assertThat(response.getBody().currentUses()).isZero();
    assertThat(response.getBody().createdAt()).isNotNull();
    assertThat(response.getHeaders().getLocation()).isNotNull();
  }

  @Test
  void shouldRejectDuplicateCodeIgnoringCase() {
    assertThat(createCoupon("WIOSNA", "PL", 5).getStatusCode()).isEqualTo(HttpStatus.CREATED);

    ResponseEntity<String> duplicate =
        rest.postForEntity(
            "/api/v1/coupons", new CreateCouponRequest("wiosna", "PL", 3), String.class);

    assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(duplicate.getBody()).contains("DUPLICATE_CODE");
  }

  @Test
  void shouldRedeemCouponLookingUpCodeIgnoringCase() {
    createCoupon("WIOSNA", "PL", 5);

    ResponseEntity<RedemptionResponse> response = redeem("wiosna", "user-1");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().currentUses()).isEqualTo(1);
    assertThat(response.getBody().remainingUses()).isEqualTo(4);
  }

  @Test
  void shouldReturnNotFoundForUnknownCode() {
    ResponseEntity<String> response = redeemRaw("DOES-NOT-EXIST", "user-1");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(response.getBody()).contains("COUPON_NOT_FOUND");
  }

  @Test
  void shouldRejectRedemptionFromDisallowedCountry() {
    createCoupon("WIOSNA", "PL", 5);
    when(geoLocationService.resolveCountry(anyString())).thenReturn("DE");

    ResponseEntity<String> response = redeemRaw("WIOSNA", "user-1");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    assertThat(response.getBody()).contains("COUNTRY_NOT_ALLOWED");
  }

  @Test
  void shouldRejectRedemptionWhenExhausted() {
    createCoupon("WIOSNA", "PL", 1);
    assertThat(redeem("WIOSNA", "user-1").getStatusCode()).isEqualTo(HttpStatus.OK);

    ResponseEntity<String> response = redeemRaw("WIOSNA", "user-2");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody()).contains("COUPON_EXHAUSTED");
  }

  @Test
  void shouldRejectSecondRedemptionBySameUser() {
    createCoupon("WIOSNA", "PL", 5);
    assertThat(redeem("WIOSNA", "user-1").getStatusCode()).isEqualTo(HttpStatus.OK);

    ResponseEntity<String> response = redeemRaw("WIOSNA", "user-1");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody()).contains("COUPON_ALREADY_USED");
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
