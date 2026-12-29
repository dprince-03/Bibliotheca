package org.bibliotheca.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SignInThrottleTest {

  static final SignInThrottle THROTTLE = SignInThrottle.DEFAULT;
  static final Instant T0 = Instant.parse("2027-01-01T00:00:00Z");

  @Test
  void theTenthFailureInFifteenMinutesLocksForFifteenMinutes() {
    SignInThrottle.Failures failures = SignInThrottle.Failures.NONE;
    for (int i = 1; i <= 9; i++) {
      SignInThrottle.AfterFailure after = THROTTLE.fail(failures, T0.plusSeconds(i * 60));
      assertThat(after.justLocked()).as("failure %d", i).isFalse();
      failures = after.failures();
    }
    Instant tenth = T0.plusSeconds(600);
    SignInThrottle.AfterFailure locked = THROTTLE.fail(failures, tenth);

    assertThat(locked.justLocked()).isTrue();
    assertThat(locked.failures().lockedAt(tenth.plus(Duration.ofMinutes(14)))).isTrue();
    assertThat(locked.failures().lockedAt(tenth.plus(Duration.ofMinutes(15)))).isFalse();
  }

  @Test
  void aFailureEveryTwoMinutesNeverLocks() {
    // At most 8 fit in one 15-minute window; the count starts again with the next window.
    SignInThrottle.Failures failures = SignInThrottle.Failures.NONE;
    for (int i = 0; i < 60; i++) {
      SignInThrottle.AfterFailure after =
          THROTTLE.fail(failures, T0.plus(Duration.ofMinutes(2L * i)));
      assertThat(after.justLocked()).as("failure %d", i).isFalse();
      failures = after.failures();
    }
    assertThat(failures.count()).isLessThan(10);
  }

  @Test
  void aLockIsAnnouncedOnce() {
    SignInThrottle.Failures failures = SignInThrottle.Failures.NONE;
    int announced = 0;
    for (int i = 0; i < 15; i++) {
      SignInThrottle.AfterFailure after = THROTTLE.fail(failures, T0.plusSeconds(i));
      announced += after.justLocked() ? 1 : 0;
      failures = after.failures();
    }
    assertThat(announced).isEqualTo(1);
  }
}
