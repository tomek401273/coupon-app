package com.example.coupon.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "coupon.geo")
public record CouponGeoProperties(
    String baseUrl,
    Duration connectTimeout,
    Duration readTimeout,
    String fallbackCountry,
    Duration cacheTtl,
    Long cacheMaxSize) {

  public CouponGeoProperties {
    if (connectTimeout == null) {
      connectTimeout = Duration.ofSeconds(2);
    }
    if (readTimeout == null) {
      readTimeout = Duration.ofSeconds(2);
    }
    if (cacheTtl == null) {
      cacheTtl = Duration.ofHours(24);
    }
    if (cacheMaxSize == null) {
      cacheMaxSize = 10_000L;
    }
  }
}
