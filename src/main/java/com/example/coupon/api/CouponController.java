package com.example.coupon.api;

import com.example.coupon.api.dto.CouponResponse;
import com.example.coupon.api.dto.CreateCouponRequest;
import com.example.coupon.api.dto.RedeemRequest;
import com.example.coupon.api.dto.RedemptionResponse;
import com.example.coupon.domain.Coupon;
import com.example.coupon.geo.ClientIpResolver;
import com.example.coupon.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/coupons")
@Tag(name = "Coupons", description = "Create coupons and register coupon usage")
public class CouponController {

  private final CouponService couponService;
  private final ClientIpResolver clientIpResolver;

  public CouponController(CouponService couponService, ClientIpResolver clientIpResolver) {
    this.couponService = couponService;
    this.clientIpResolver = clientIpResolver;
  }

  @PostMapping
  @Operation(summary = "Create a new coupon")
  public ResponseEntity<CouponResponse> create(
      @Valid @RequestBody CreateCouponRequest request, UriComponentsBuilder uriBuilder) {
    Coupon coupon =
        couponService.createCoupon(request.code(), request.country(), request.maxUses());
    URI location =
        uriBuilder.path("/api/v1/coupons/{code}").buildAndExpand(coupon.getCode()).toUri();
    return ResponseEntity.created(location).body(CouponResponse.from(coupon));
  }

  @PostMapping("/{code}/redemptions")
  @Operation(summary = "Register a coupon usage by a user")
  public RedemptionResponse redeem(
      @PathVariable String code,
      @Valid @RequestBody RedeemRequest request,
      HttpServletRequest httpRequest) {
    String clientIp = clientIpResolver.resolve(httpRequest);
    Coupon coupon = couponService.redeem(code, request.userId(), clientIp);
    return RedemptionResponse.of(coupon, request.userId());
  }
}
