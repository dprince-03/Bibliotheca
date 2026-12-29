package org.bibliotheca.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SessionPolicyTest {

  static final SessionPolicy POLICY = SessionPolicy.DEFAULT;
  static final Instant START = Instant.parse("2027-01-01T00:00:00Z");

  @Test
  void aSessionEndsAfterThirtyIdleDays() {
    assertThat(POLICY.ended(START, START, START.plus(Duration.ofDays(29)))).isFalse();
    assertThat(POLICY.ended(START, START, START.plus(Duration.ofDays(30)))).isTrue();
  }

  @Test
  void aSessionEndsAfterNinetyDaysHoweverOftenItIsUsed() {
    Instant lastUsed = START.plus(Duration.ofDays(89));
    assertThat(POLICY.ended(START, lastUsed, START.plus(Duration.ofDays(89)))).isFalse();
    assertThat(POLICY.ended(START, lastUsed, START.plus(Duration.ofDays(90)))).isTrue();
  }

  @Test
  void accessTokensStayShort() {
    assertThatThrownBy(
            () -> new SessionPolicy(Duration.ofHours(1), Duration.ofDays(1), Duration.ofDays(2)))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
