package com.example.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.example.coupon.api.dto.CreateCouponRequest;
import com.example.coupon.api.dto.RedeemRequest;
import com.example.coupon.domain.Coupon;
import com.example.coupon.geo.GeoLocationService;
import com.example.coupon.repository.CouponRedemptionRepository;
import com.example.coupon.repository.CouponRepository;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class CouponConcurrencyIT extends AbstractIntegrationTest {

  private static final int MAX_USES = 50;
  private static final int CONCURRENT_USERS = 200;

  @Autowired private TestRestTemplate rest;
  @Autowired private CouponRepository couponRepository;
  @Autowired private CouponRedemptionRepository redemptionRepository;

  @MockitoBean private GeoLocationService geoLocationService;

  @BeforeEach
  void setUp() {
    redemptionRepository.deleteAll();
    couponRepository.deleteAll();
    when(geoLocationService.resolveCountry(anyString())).thenReturn("PL");
  }

  @Test
  void shouldNeverExceedMaxUsesUnderConcurrentRedemptions() throws Exception {
    rest.postForEntity(
        "/api/v1/coupons", new CreateCouponRequest("RUSH", "PL", MAX_USES), Void.class);

    AtomicInteger successes = new AtomicInteger();
    AtomicInteger conflicts = new AtomicInteger();
    CountDownLatch startGate = new CountDownLatch(1);

    try (ExecutorService pool = Executors.newFixedThreadPool(32)) {
      List<Future<HttpStatus>> futures =
          java.util.stream.IntStream.range(0, CONCURRENT_USERS)
              .mapToObj(i -> (Callable<HttpStatus>) () -> redeemFor("user-" + i, startGate))
              .map(pool::submit)
              .toList();

      startGate.countDown(); // release all threads at once to maximise contention

      for (Future<HttpStatus> future : futures) {
        HttpStatus status = future.get();
        if (status == HttpStatus.OK) {
          successes.incrementAndGet();
        } else if (status == HttpStatus.CONFLICT) {
          conflicts.incrementAndGet();
        }
      }
    }

    assertThat(successes.get()).isEqualTo(MAX_USES);
    assertThat(conflicts.get()).isEqualTo(CONCURRENT_USERS - MAX_USES);

    Coupon coupon = couponRepository.findByCodeIgnoreCase("RUSH").orElseThrow();
    assertThat(coupon.getCurrentUses()).isEqualTo(MAX_USES);
    assertThat(redemptionRepository.count()).isEqualTo(MAX_USES);
  }

  private HttpStatus redeemFor(String userId, CountDownLatch startGate)
      throws InterruptedException {
    startGate.await();
    return HttpStatus.valueOf(
        rest.postForEntity(
                "/api/v1/coupons/{code}/redemptions",
                new RedeemRequest(userId),
                String.class,
                "RUSH")
            .getStatusCode()
            .value());
  }
}
