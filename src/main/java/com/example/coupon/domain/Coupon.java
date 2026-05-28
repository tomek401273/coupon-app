package com.example.coupon.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "coupons")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA
public class Coupon {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 64)
  private String code;

  @Column(nullable = false, length = 2)
  private String country;

  @Column(name = "max_uses", nullable = false)
  private int maxUses;

  @Column(name = "current_uses", nullable = false)
  private int currentUses;

  @Generated(event = EventType.INSERT)
  @Column(name = "created_at", nullable = false, updatable = false, insertable = false)
  private Instant createdAt;

  public Coupon(String code, String country, int maxUses) {
    this.code = code;
    this.country = country;
    this.maxUses = maxUses;
    this.currentUses = 0;
  }
}
