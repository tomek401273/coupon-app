package com.example.coupon.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

  @Mock private CouponRepository couponRepository;
  @Mock private CouponRedemptionRepository redemptionRepository;
  @Mock private GeoLocationService geoLocationService;

  @InjectMocks private CouponService couponService;

  @Test
  void shouldNormalizeCountryToUppercaseOnCreate() {
    when(couponRepository.saveAndFlush(any(Coupon.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    Coupon created = couponService.createCoupon("WIOSNA", "pl", 5);

    assertThat(created.getCountry()).isEqualTo("PL");
  }

  @Test
  void shouldTranslateUniqueViolationToDuplicateException() {
    when(couponRepository.saveAndFlush(any(Coupon.class)))
        .thenThrow(new DataIntegrityViolationException("duplicate key"));

    assertThatThrownBy(() -> couponService.createCoupon("WIOSNA", "PL", 5))
        .isInstanceOf(DuplicateCouponCodeException.class);
  }

  @Test
  void shouldRedeemWhenAllChecksPass() {
    Coupon coupon = couponWith(1L, "WIOSNA", "PL");
    when(couponRepository.findByCodeIgnoreCase("wiosna")).thenReturn(Optional.of(coupon));
    when(geoLocationService.resolveCountry("1.2.3.4")).thenReturn("PL");
    when(couponRepository.incrementUsageIfAvailable(1L)).thenReturn(1);
    when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));

    Coupon result = couponService.redeem("wiosna", "user-1", "1.2.3.4");

    assertThat(result).isSameAs(coupon);
    verify(redemptionRepository).saveAndFlush(any(CouponRedemption.class));
    verify(couponRepository).incrementUsageIfAvailable(1L);
  }

  @Test
  void shouldThrowWhenCouponNotFound() {
    when(couponRepository.findByCodeIgnoreCase(anyString())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> couponService.redeem("nope", "user-1", "1.2.3.4"))
        .isInstanceOf(CouponNotFoundException.class);
    verify(redemptionRepository, never()).saveAndFlush(any());
  }

  @Test
  void shouldThrowWhenCountryNotAllowed() {
    Coupon coupon = couponWith(1L, "WIOSNA", "PL");
    when(couponRepository.findByCodeIgnoreCase("WIOSNA")).thenReturn(Optional.of(coupon));
    when(geoLocationService.resolveCountry("1.2.3.4")).thenReturn("DE");

    assertThatThrownBy(() -> couponService.redeem("WIOSNA", "user-1", "1.2.3.4"))
        .isInstanceOf(CountryNotAllowedException.class);
    verify(couponRepository, never()).incrementUsageIfAvailable(anyLong());
  }

  @Test
  void shouldThrowWhenUserAlreadyRedeemed() {
    Coupon coupon = couponWith(1L, "WIOSNA", "PL");
    when(couponRepository.findByCodeIgnoreCase("WIOSNA")).thenReturn(Optional.of(coupon));
    when(geoLocationService.resolveCountry("1.2.3.4")).thenReturn("PL");
    when(redemptionRepository.saveAndFlush(any(CouponRedemption.class)))
        .thenThrow(new DataIntegrityViolationException("unique (coupon_id, user_id)"));

    assertThatThrownBy(() -> couponService.redeem("WIOSNA", "user-1", "1.2.3.4"))
        .isInstanceOf(CouponAlreadyUsedException.class);
    verify(couponRepository, never()).incrementUsageIfAvailable(anyLong());
  }

  @Test
  void shouldThrowWhenExhausted() {
    Coupon coupon = couponWith(1L, "WIOSNA", "PL");
    when(couponRepository.findByCodeIgnoreCase("WIOSNA")).thenReturn(Optional.of(coupon));
    when(geoLocationService.resolveCountry("1.2.3.4")).thenReturn("PL");
    when(couponRepository.incrementUsageIfAvailable(1L)).thenReturn(0);

    assertThatThrownBy(() -> couponService.redeem("WIOSNA", "user-1", "1.2.3.4"))
        .isInstanceOf(CouponExhaustedException.class);
  }

  private static Coupon couponWith(Long id, String code, String country) {
    Coupon coupon = org.mockito.Mockito.mock(Coupon.class);
    lenient().when(coupon.getId()).thenReturn(id);
    lenient().when(coupon.getCode()).thenReturn(code);
    lenient().when(coupon.getCountry()).thenReturn(country);
    return coupon;
  }
}
