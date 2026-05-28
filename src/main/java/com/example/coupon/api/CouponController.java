package com.example.coupon.api;

import com.example.coupon.api.dto.CouponPageResponse;
import com.example.coupon.api.dto.CouponResponse;
import com.example.coupon.api.dto.CreateCouponRequest;
import com.example.coupon.api.dto.RedeemRequest;
import com.example.coupon.api.dto.RedemptionResponse;
import com.example.coupon.api.generated.CouponsApi;
import com.example.coupon.domain.Coupon;
import com.example.coupon.geo.ClientIpResolver;
import com.example.coupon.service.CouponService;
import com.example.coupon.service.RedeemCouponUseCase;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequiredArgsConstructor
public class CouponController implements CouponsApi {

  private final CouponService couponService;
  private final RedeemCouponUseCase redeemCouponUseCase;
  private final ClientIpResolver clientIpResolver;

  @Override
  public ResponseEntity<CouponResponse> createCoupon(CreateCouponRequest request) {
    Coupon coupon =
        couponService.createCoupon(request.getCode(), request.getCountry(), request.getMaxUses());
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{code}")
            .buildAndExpand(coupon.getCode())
            .toUri();
    return ResponseEntity.created(location).body(CouponDtoMapper.toCouponResponse(coupon));
  }

  @Override
  public ResponseEntity<CouponPageResponse> listCoupons(
      String country, Integer page, Integer size) {
    Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    Page<Coupon> result = couponService.listCoupons(country, pageable);
    return ResponseEntity.ok(CouponDtoMapper.toCouponPageResponse(result));
  }

  @Override
  public ResponseEntity<RedemptionResponse> redeemCoupon(String code, RedeemRequest request) {
    // Extracting the client IP is a web concern, so it stays in the controller; only the
    // resolved IP flows downstream, keeping the use case free of HttpServletRequest. The
    // request is fetched from the current request context because the method signature is
    // fixed by the generated CouponsApi interface and cannot take it as a parameter.
    String clientIp = clientIpResolver.resolve(currentRequest());
    Coupon coupon = redeemCouponUseCase.redeem(code, request.getUserId(), clientIp);
    return ResponseEntity.ok(CouponDtoMapper.toRedemptionResponse(coupon, request.getUserId()));
  }

  private static HttpServletRequest currentRequest() {
    return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
        .getRequest();
  }
}
