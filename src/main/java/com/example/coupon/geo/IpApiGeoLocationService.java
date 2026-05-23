package com.example.coupon.geo;

import com.example.coupon.config.CouponGeoProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
  }

  @Override
  public String resolveCountry(String ip) {
    if (isLocalOrPrivate(ip)) {
      log.debug("IP {} is local/private; using fallback country {}", ip, fallbackCountry);
      return fallbackCountry;
    }
    try {
      IpApiResponse response =
          restClient
              .get()
              .uri("/json/{ip}?fields=status,countryCode", ip)
              .retrieve()
              .body(IpApiResponse.class);
      if (response != null
          && "success".equals(response.status())
          && response.countryCode() != null) {
        return normalize(response.countryCode());
      }
      log.warn("Geolocation lookup for IP {} returned no country; using fallback", ip);
      return fallbackCountry;
    } catch (RuntimeException ex) {
      log.warn("Geolocation lookup for IP {} failed ({}); using fallback", ip, ex.toString());
      return fallbackCountry;
    }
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
