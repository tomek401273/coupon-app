package com.example.coupon.geo;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

@Component
public class ClientIpResolver {

  private static final String X_FORWARDED_FOR = "X-Forwarded-For";

  /**
   * Resolves the originating client IP, honouring the first hop of the {@code X-Forwarded-For}
   * header when the service runs behind a proxy or load balancer, and falling back to the socket
   * remote address otherwise.
   */
  public String resolve(HttpServletRequest request) {
    String forwardedFor = request.getHeader(X_FORWARDED_FOR);
    if (forwardedFor != null && !forwardedFor.isBlank()) {
      String firstHop = forwardedFor.split(",")[0].trim();
      if (!firstHop.isBlank()) {
        return firstHop;
      }
    }
    return request.getRemoteAddr();
  }
}
