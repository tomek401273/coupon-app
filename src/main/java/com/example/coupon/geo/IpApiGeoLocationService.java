package com.example.coupon.geo;

import com.example.coupon.config.CouponGeoProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class IpApiGeoLocationService implements GeoLocationService {

  private static final Logger log = LoggerFactory.getLogger(IpApiGeoLocationService.class);

  private final RestClient restClient;
  private final String fallbackCountry;

  // Caches only authoritative IP -> country resolutions (see resolveCountry). The
  // mapping is stable, so this collapses repeat lookups for the same IP into one
  // external call and shields the rate-limited provider. Bounded and TTL'd so it
  // cannot grow without limit or pin a stale country forever.
  private final Cache<String, String> countryByIp;

  public IpApiGeoLocationService(
      RestClient.Builder restClientBuilder, CouponGeoProperties properties) {
    var requestFactory =
        ClientHttpRequestFactoryBuilder.detect()
            .build(
                ClientHttpRequestFactorySettings.defaults()
                    .withConnectTimeout(properties.connectTimeout())
                    .withReadTimeout(properties.readTimeout()));
    this.restClient =
        restClientBuilder.baseUrl(properties.baseUrl()).requestFactory(requestFactory).build();
    this.fallbackCountry = normalize(properties.fallbackCountry());
    this.countryByIp =
        Caffeine.newBuilder()
            .maximumSize(properties.cacheMaxSize())
            .expireAfterWrite(properties.cacheTtl())
            .build();
  }

  // Transport failures (timeouts, 5xx) propagate so the circuit breaker can count
  // them and trip; once open, calls short-circuit straight to the fallback instead
  // of hammering a struggling provider. A well-formed "no country" answer is not a
  // failure, so it returns the fallback inline without tripping the breaker.
  //
  // Only authoritative resolutions are cached. The fallback country (returned for
  // local/private IPs, "no country" answers, and breaker-open failures) is never
  // cached, so a provider outage cannot pin the wrong country to an IP once the
  // provider recovers.
  @Override
  @CircuitBreaker(name = "geo", fallbackMethod = "resolveCountryFallback")
  public String resolveCountry(String ip) {
    if (isLocalOrPrivate(ip)) {
      log.debug("IP {} is local/private; using fallback country {}", ip, fallbackCountry);
      return fallbackCountry;
    }
    String cached = countryByIp.getIfPresent(ip);
    if (cached != null) {
      return cached;
    }
    IpApiResponse response =
        restClient
            .get()
            .uri("/json/{ip}?fields=status,countryCode", ip)
            .retrieve()
            .body(IpApiResponse.class);
    if (response != null && "success".equals(response.status()) && response.countryCode() != null) {
      String country = normalize(response.countryCode());
      countryByIp.put(ip, country);
      return country;
    }
    log.warn("Geolocation lookup for IP {} returned no country; using fallback", ip);
    return fallbackCountry;
  }

  @SuppressWarnings("unused")
  private String resolveCountryFallback(String ip, Throwable ex) {
    log.warn("Geolocation lookup for IP {} failed ({}); using fallback", ip, ex.toString());
    return fallbackCountry;
  }

  private static boolean isLocalOrPrivate(String ip) {
    if (ip == null || ip.isBlank()) {
      return true;
    }
    try {
      InetAddress address = InetAddress.getByName(ip);
      return address.isLoopbackAddress()
          || address.isAnyLocalAddress()
          || address.isSiteLocalAddress()
          || address.isLinkLocalAddress();
    } catch (UnknownHostException ex) {
      return true;
    }
  }

  private static String normalize(String country) {
    return country == null ? null : country.trim().toUpperCase(Locale.ROOT);
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  record IpApiResponse(String status, String countryCode) {}
}
