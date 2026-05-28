package com.example.coupon.geo;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.coupon.config.CouponGeoProperties;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

class IpApiGeoLocationServiceTest {

  private static final String FALLBACK_COUNTRY = "US";
  private static final String PUBLIC_IP = "8.8.8.8";

  @RegisterExtension
  static WireMockExtension wireMock =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  private IpApiGeoLocationService service() {
    CouponGeoProperties properties =
        new CouponGeoProperties(
            wireMock.baseUrl(),
            Duration.ofSeconds(5),
            Duration.ofSeconds(5),
            FALLBACK_COUNTRY,
            Duration.ofHours(1),
            1_000L);
    return new IpApiGeoLocationService(RestClient.builder(), properties);
  }

  @Test
  void shouldReturnNormalizedCountryWhenLookupSucceeds() {
    wireMock.stubFor(
        get(urlPathEqualTo("/json/" + PUBLIC_IP))
            .willReturn(okJson("{\"status\":\"success\",\"countryCode\":\"pl\"}")));

    String country = service().resolveCountry(PUBLIC_IP);

    assertThat(country).isEqualTo("PL");
  }

  @Test
  void shouldUseFallbackWhenApiStatusIsNotSuccess() {
    wireMock.stubFor(
        get(urlPathEqualTo("/json/" + PUBLIC_IP))
            .willReturn(okJson("{\"status\":\"fail\",\"countryCode\":null}")));

    String country = service().resolveCountry(PUBLIC_IP);

    assertThat(country).isEqualTo(FALLBACK_COUNTRY);
  }

  @Test
  void shouldUseFallbackWhenCountryCodeIsMissing() {
    wireMock.stubFor(
        get(urlPathEqualTo("/json/" + PUBLIC_IP)).willReturn(okJson("{\"status\":\"success\"}")));

    String country = service().resolveCountry(PUBLIC_IP);

    assertThat(country).isEqualTo(FALLBACK_COUNTRY);
  }

  @Test
  void shouldPropagateErrorWhenApiReturnsServerError() {
    // The raw method lets transport failures propagate so the circuit breaker can
    // count them; graceful degradation to the fallback country happens in the
    // resilience layer (verified in GeoCircuitBreakerIT, where the bean is proxied).
    wireMock.stubFor(
        get(urlPathEqualTo("/json/" + PUBLIC_IP)).willReturn(aResponse().withStatus(500)));

    IpApiGeoLocationService service = service();
    assertThatThrownBy(() -> service.resolveCountry(PUBLIC_IP))
        .isInstanceOf(HttpServerErrorException.class);
  }

  @Test
  void shouldUseFallbackForLocalIpWithoutCallingApi() {
    String country = service().resolveCountry("127.0.0.1");

    assertThat(country).isEqualTo(FALLBACK_COUNTRY);
    wireMock.verify(0, getRequestedFor(anyUrl()));
  }

  @Test
  void shouldCacheAuthoritativeResultAndNotCallApiTwice() {
    wireMock.stubFor(
        get(urlPathEqualTo("/json/" + PUBLIC_IP))
            .willReturn(okJson("{\"status\":\"success\",\"countryCode\":\"pl\"}")));
    IpApiGeoLocationService service = service();

    assertThat(service.resolveCountry(PUBLIC_IP)).isEqualTo("PL");
    assertThat(service.resolveCountry(PUBLIC_IP)).isEqualTo("PL");

    // Second lookup is served from cache; the provider is hit only once.
    wireMock.verify(1, getRequestedFor(urlPathEqualTo("/json/" + PUBLIC_IP)));
  }

  @Test
  void shouldNotCacheFallbackSoLaterSuccessIsResolved() {
    wireMock.stubFor(
        get(urlPathEqualTo("/json/" + PUBLIC_IP))
            .willReturn(okJson("{\"status\":\"fail\",\"countryCode\":null}")));
    IpApiGeoLocationService service = service();

    assertThat(service.resolveCountry(PUBLIC_IP)).isEqualTo(FALLBACK_COUNTRY);

    // The fallback must not be cached: once the provider answers authoritatively,
    // the IP resolves to the real country instead of staying pinned to the fallback.
    wireMock.stubFor(
        get(urlPathEqualTo("/json/" + PUBLIC_IP))
            .willReturn(okJson("{\"status\":\"success\",\"countryCode\":\"DE\"}")));

    assertThat(service.resolveCountry(PUBLIC_IP)).isEqualTo("DE");
    wireMock.verify(2, getRequestedFor(urlPathEqualTo("/json/" + PUBLIC_IP)));
  }

  // isLocalOrPrivate is exercised through resolveCountry: a null/blank or
  // loopback/wildcard/site-local/link-local address resolves to the fallback
  // without ever calling the external provider.
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "   ", // blank
        "::1", // IPv6 loopback
        "0.0.0.0", // wildcard / any-local
        "10.0.0.1", // private (site-local)
        "172.16.0.1", // private (site-local)
        "192.168.1.1", // private (site-local)
        "169.254.0.1", // link-local
        "fe80::1" // IPv6 link-local
      })
  void shouldUseFallbackForLocalOrPrivateIpWithoutCallingApi(String ip) {
    assertThat(service().resolveCountry(ip)).isEqualTo(FALLBACK_COUNTRY);
    wireMock.verify(0, getRequestedFor(anyUrl()));
  }

  @Test
  void shouldUseFallbackForLocalOrPrivateIpWithoutCallingApiWhenIpIsNull() {
    assertThat(service().resolveCountry(null)).isEqualTo(FALLBACK_COUNTRY);
    wireMock.verify(0, getRequestedFor(anyUrl()));
  }
}
