package com.example.coupon.domain.exception;

public class CountryNotAllowedException extends RuntimeException {

  public CountryNotAllowedException(String couponCountry, String requestCountry) {
    super(
        "Coupon is restricted to country %s but the request originates from %s"
            .formatted(couponCountry, requestCountry));
  }
}
