package com.example.coupon.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.coupon.domain.exception.CountryNotAllowedException;
import com.example.coupon.domain.exception.CouponExhaustedException;
import com.example.coupon.domain.exception.CouponNotFoundException;
import com.example.coupon.geo.ClientIpResolver;
import com.example.coupon.service.CouponService;
import com.example.coupon.service.RedeemCouponUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CouponController.class)
class CouponControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private CouponService couponService;
  @MockitoBean private RedeemCouponUseCase redeemCouponUseCase;
  @MockitoBean private ClientIpResolver clientIpResolver;

  @Test
  void shouldReturnBadRequestWhenCodeMissing() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/coupons")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"country\":\"PL\",\"maxUses\":5}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.errors").isArray());
  }

  @Test
  void shouldReturnBadRequestWhenCountryNotIsoCode() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/coupons")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"WIOSNA\",\"country\":\"Poland\",\"maxUses\":5}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void shouldReturnBadRequestWhenMaxUsesNotPositive() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/coupons")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"WIOSNA\",\"country\":\"PL\",\"maxUses\":0}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void shouldMapNotFoundToProblemDetail() throws Exception {
    when(clientIpResolver.resolve(any())).thenReturn("1.2.3.4");
    when(redeemCouponUseCase.redeem(anyString(), anyString(), anyString()))
        .thenThrow(new CouponNotFoundException("NOPE"));

    mockMvc
        .perform(
            post("/api/v1/coupons/NOPE/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"u1\"}"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("COUPON_NOT_FOUND"));
  }

  @Test
  void shouldMapCountryNotAllowedToForbidden() throws Exception {
    when(clientIpResolver.resolve(any())).thenReturn("1.2.3.4");
    when(redeemCouponUseCase.redeem(anyString(), anyString(), anyString()))
        .thenThrow(new CountryNotAllowedException("PL", "DE"));

    mockMvc
        .perform(
            post("/api/v1/coupons/WIOSNA/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"u1\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("COUNTRY_NOT_ALLOWED"));
  }

  @Test
  void shouldMapExhaustedToConflict() throws Exception {
    when(clientIpResolver.resolve(any())).thenReturn("1.2.3.4");
    when(redeemCouponUseCase.redeem(anyString(), anyString(), anyString()))
        .thenThrow(new CouponExhaustedException("WIOSNA"));

    mockMvc
        .perform(
            post("/api/v1/coupons/WIOSNA/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"u1\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("COUPON_EXHAUSTED"));
  }

  @Test
  void shouldReturnBadRequestWhenUserIdMissingOnRedeem() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/coupons/WIOSNA/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void shouldMapUnexpectedExceptionToProblemDetailWithoutLeakingMessage() throws Exception {
    when(clientIpResolver.resolve(any())).thenReturn("1.2.3.4");
    when(redeemCouponUseCase.redeem(anyString(), anyString(), anyString()))
        .thenThrow(new IllegalStateException("internal boom with sensitive details"));

    mockMvc
        .perform(
            post("/api/v1/coupons/WIOSNA/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"u1\"}"))
        .andExpect(status().isInternalServerError())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
        .andExpect(jsonPath("$.detail").value("An unexpected error occurred"))
        .andExpect(jsonPath("$.detail").value(not(containsString("boom"))));
  }
}
