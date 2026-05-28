package com.example.coupon;

import com.example.coupon.repository.CouponRedemptionRepository;
import com.example.coupon.repository.CouponRepository;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

  // Singleton container started once per JVM and shared across all integration
  // test classes. This keeps Spring's cached application context valid: a
  // per-class container would be stopped after the first class, leaving the
  // reused context pointing at a dead database.
  @ServiceConnection
  static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

  static {
    POSTGRES.start();
  }

  @Autowired private CouponRedemptionRepository redemptionRepository;
  @Autowired private CouponRepository couponRepository;

  // Runs after every test in every subclass, even when the test throws, so each
  // test leaves the shared database empty for the next one. Children first (FK),
  // then parents.
  @AfterEach
  void cleanDatabase() {
    redemptionRepository.deleteAll();
    couponRepository.deleteAll();
  }
}
