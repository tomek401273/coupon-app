package com.example.coupon;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.coupon.geo.GeoLocationService;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

// A small sliding window makes the breaker trip after three failures so the test
// stays fast and deterministic; a long open-state duration keeps it OPEN for the
// short-circuit assertion.
@TestPropertySource(
    properties = {
      "resilience4j.circuitbreaker.instances.geo.sliding-window-size=3",
      "resilience4j.circuitbreaker.instances.geo.minimum-number-of-calls=3",
      "resilience4j.circuitbreaker.instances.geo.failure-rate-threshold=50",
      "resilience4j.circuitbreaker.instances.geo.wait-duration-in-open-state=60s",
      "resilience4j.circuitbreaker.instances.geo.automatic-transition-from-open-to-half-open-enabled=false"
    })
class GeoCircuitBreakerIT extends AbstractIntegrationTest {

  private static final String PUBLIC_IP = "8.8.8.8";

  @RegisterExtension
  static WireMockExtension wireMock =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  @DynamicPropertySource
  static void geoProperties(DynamicPropertyRegistry registry) {
    registry.add("coupon.geo.base-url", wireMock::baseUrl);
  }

  @Autowired private GeoLocationService geoLocationService;
  @Autowired private CircuitBreakerRegistry circuitBreakerRegistry;

  @BeforeEach
  void resetBreaker() {
    circuitBreakerRegistry.circuitBreaker("geo").reset();
    wireMock.stubFor(get(urlPathMatching("/json/.*")).willReturn(aResponse().withStatus(500)));
  }

  @Test
  void shouldReturnFallbackCountryWhenProviderFails() {
    assertThat(geoLocationService.resolveCountry(PUBLIC_IP)).isEqualTo("PL");
  }

  @Test
  void shouldOpenCircuitAndShortCircuitAfterRepeatedFailures() {
    CircuitBreaker breaker = circuitBreakerRegistry.circuitBreaker("geo");

    for (int i = 0; i < 3; i++) {
      assertThat(geoLocationService.resolveCountry(PUBLIC_IP)).isEqualTo("PL");
    }

    assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);

    // While open, calls fall through to the fallback without reaching the provider.
    wireMock.resetRequests();
    assertThat(geoLocationService.resolveCountry(PUBLIC_IP)).isEqualTo("PL");
    wireMock.verify(0, getRequestedFor(urlPathMatching("/json/.*")));
  }
}
