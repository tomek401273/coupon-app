package com.example.coupon.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "coupon.geo")
public record CouponGeoProperties(
    String baseUrl, Duration connectTimeout, Duration readTimeout, String fallbackCountry) {

  public CouponGeoProperties {
    if (connectTimeout == null) {
      connectTimeout = Duration.ofSeconds(2);
    }
    if (readTimeout == null) {
      readTimeout = Duration.ofSeconds(2);
    }
  }
}
