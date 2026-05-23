package com.example.coupon.domain.exception;

public class DuplicateCouponCodeException extends RuntimeException {

  public DuplicateCouponCodeException(String code) {
    super("A coupon with this code already exists: " + code);
  }
}
