package com.example.coupon.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "coupon_redemptions")
public class CouponRedemption {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "coupon_id", nullable = false)
  private Long couponId;

  @Column(name = "user_id", nullable = false, length = 128)
  private String userId;

  @Column(nullable = false, length = 2)
  private String country;

  @Generated(event = EventType.INSERT)
  @Column(name = "redeemed_at", nullable = false, updatable = false, insertable = false)
  private Instant redeemedAt;

  protected CouponRedemption() {
    // for JPA
  }

  public CouponRedemption(Long couponId, String userId, String country) {
    this.couponId = couponId;
    this.userId = userId;
    this.country = country;
  }

  public Long getId() {
    return id;
  }

  public Long getCouponId() {
    return couponId;
  }

  public String getUserId() {
    return userId;
  }

  public String getCountry() {
    return country;
  }

  public Instant getRedeemedAt() {
    return redeemedAt;
  }
}
