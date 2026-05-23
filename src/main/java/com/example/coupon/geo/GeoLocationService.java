package com.example.coupon.geo;

public interface GeoLocationService {

  /**
   * Resolves the ISO 3166-1 alpha-2 country code for the given client IP address.
   *
   * @param ip the client IP address
   * @return the uppercase alpha-2 country code (e.g. {@code "PL"})
   */
  String resolveCountry(String ip);
}
