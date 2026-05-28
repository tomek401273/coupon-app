package com.example.coupon.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class CouponGeoPropertiesTest {

  @Test
  void shouldApplyDefaultsWhenOptionalValuesAreNull() {
    CouponGeoProperties properties =
        new CouponGeoProperties("http://geo.example", null, null, "PL", null, null);

    assertThat(properties.connectTimeout()).isEqualTo(Duration.ofSeconds(2));
    assertThat(properties.readTimeout()).isEqualTo(Duration.ofSeconds(2));
    assertThat(properties.cacheTtl()).isEqualTo(Duration.ofHours(24));
    assertThat(properties.cacheMaxSize()).isEqualTo(10_000L);
    // Values without a default are left untouched.
    assertThat(properties.baseUrl()).isEqualTo("http://geo.example");
    assertThat(properties.fallbackCountry()).isEqualTo("PL");
  }

  @Test
  void shouldKeepProvidedValues() {
    CouponGeoProperties properties =
        new CouponGeoProperties(
            "http://geo.example",
            Duration.ofMillis(500),
            Duration.ofSeconds(3),
            "DE",
            Duration.ofHours(1),
            500L);

    assertThat(properties.connectTimeout()).isEqualTo(Duration.ofMillis(500));
    assertThat(properties.readTimeout()).isEqualTo(Duration.ofSeconds(3));
    assertThat(properties.cacheTtl()).isEqualTo(Duration.ofHours(1));
    assertThat(properties.cacheMaxSize()).isEqualTo(500L);
  }
}
