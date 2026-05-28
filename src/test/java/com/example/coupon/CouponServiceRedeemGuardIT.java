package com.example.coupon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;

import com.example.coupon.domain.Coupon;
import com.example.coupon.repository.CouponRedemptionRepository;
import com.example.coupon.repository.CouponRepository;
import com.example.coupon.service.CouponService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * Integration test for the consistency guard at the end of {@link CouponService#redeem}: after the
 * conditional UPDATE claims a use (returns 1, so the row exists), the row is re-read to build the
 * response. If that read comes back empty the method throws {@link IllegalStateException}.
 *
 * <p>This state cannot occur naturally inside the single transaction, so it is simulated: the real
 * Spring context and PostgreSQL run the lookup, the redemption insert and the increment, while only
 * {@code findById} is stubbed (via a Mockito spy bean) to return empty.
 */
class CouponServiceRedeemGuardIT extends AbstractIntegrationTest {

  @Autowired private CouponService couponService;
  @Autowired private CouponRedemptionRepository redemptionRepository;
  @MockitoSpyBean private CouponRepository couponRepository;

  @Test
  void shouldFailWhenCouponDisappearsAfterSuccessfulIncrement() {
    Coupon coupon = couponService.createCoupon("WIOSNA", "PL", 5);
    doReturn(Optional.empty()).when(couponRepository).findById(coupon.getId());

    assertThatThrownBy(() -> couponService.redeem("WIOSNA", "user-1", "PL"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("disappeared after a successful usage increment");

    // The IllegalStateException rolls the transaction back, so the redemption row
    // inserted earlier in redeem() is undone — no partial state survives.
    assertThat(redemptionRepository.count()).isZero();
  }
}
