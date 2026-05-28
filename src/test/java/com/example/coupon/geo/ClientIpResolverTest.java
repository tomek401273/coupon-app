package com.example.coupon.geo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpResolverTest {

  private static final String REMOTE_ADDR = "203.0.113.9";

  private final ClientIpResolver resolver = new ClientIpResolver();

  private static MockHttpServletRequest request(String forwardedFor) {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr(REMOTE_ADDR);
    if (forwardedFor != null) {
      request.addHeader("X-Forwarded-For", forwardedFor);
    }
    return request;
  }

  @Test
  void shouldReturnRemoteAddrWhenNoForwardedForHeader() {
    assertThat(resolver.resolve(request(null))).isEqualTo(REMOTE_ADDR);
  }

  @Test
  void shouldReturnForwardedForWhenSingleHop() {
    assertThat(resolver.resolve(request("8.8.8.8"))).isEqualTo("8.8.8.8");
  }

  @Test
  void shouldReturnFirstHopWhenMultipleForwardedForHops() {
    assertThat(resolver.resolve(request("8.8.8.8, 10.0.0.1, 172.16.0.1"))).isEqualTo("8.8.8.8");
  }

  @Test
  void shouldTrimWhitespaceAroundFirstHop() {
    assertThat(resolver.resolve(request("  8.8.8.8 , 10.0.0.1"))).isEqualTo("8.8.8.8");
  }

  @Test
  void shouldFallBackToRemoteAddrWhenForwardedForIsBlank() {
    assertThat(resolver.resolve(request("   "))).isEqualTo(REMOTE_ADDR);
  }

  @Test
  void shouldFallBackToRemoteAddrWhenFirstHopIsBlank() {
    assertThat(resolver.resolve(request(" , 10.0.0.1"))).isEqualTo(REMOTE_ADDR);
  }
}
