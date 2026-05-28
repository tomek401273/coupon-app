package com.example.coupon.repository;

import com.example.coupon.domain.Coupon;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

  Optional<Coupon> findByCodeIgnoreCase(String code);

  Page<Coupon> findByCountry(String country, Pageable pageable);

  /**
   * Atomically claims one use of the coupon. The {@code current_uses < max_uses} guard is evaluated
   * inside a single SQL UPDATE, so concurrent callers cannot exceed the limit ("first come, first
   * served") even across multiple application instances.
   *
   * @return 1 if a use was claimed, 0 if the coupon is already exhausted.
   */
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
      "UPDATE Coupon c SET c.currentUses = c.currentUses + 1 "
          + "WHERE c.id = :id AND c.currentUses < c.maxUses")
  int incrementUsageIfAvailable(@Param("id") Long id);
}
