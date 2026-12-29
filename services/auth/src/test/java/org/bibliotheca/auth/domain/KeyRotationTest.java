package org.bibliotheca.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KeyRotationTest {

  static final RotationPolicy POLICY = RotationPolicy.DEFAULT;
  static final Instant T0 = Instant.parse("2027-01-01T00:00:00Z");

  @Test
  void theFirstKeySignsAtOnce() {
    KeyRotation.Plan plan = KeyRotation.plan(List.of(), T0, POLICY, UUID::randomUUID);

    assertThat(plan.delete()).isEmpty();
    assertThat(plan.create())
        .singleElement()
        .satisfies(k -> {
          assertThat(k.signFrom()).isEqualTo(T0);
          assertThat(k.signUntil()).isEqualTo(T0.plus(Duration.ofDays(90)));
          assertThat(k.publishUntil()).isEqualTo(T0.plus(Duration.ofDays(91)));
        });
  }

  @Test
  void nothingChangesMidPeriod() {
    KeySchedule key = first();

    assertThat(
            KeyRotation.plan(List.of(key), T0.plus(Duration.ofDays(30)), POLICY, UUID::randomUUID)
                .isEmpty())
        .isTrue();
  }

  @Test
  void theNextKeyIsPublishedOneDayAheadAndSignsAtTheHandover() {
    KeySchedule key = first();
    Instant dayBefore = key.signUntil().minus(Duration.ofHours(20));

    KeyRotation.Plan plan = KeyRotation.plan(List.of(key), dayBefore, POLICY, UUID::randomUUID);

    assertThat(plan.create())
        .singleElement()
        .satisfies(next -> {
          assertThat(next.publishFrom()).isEqualTo(dayBefore);
          assertThat(next.signFrom()).isEqualTo(key.signUntil());
        });
    KeySchedule next = plan.create().getFirst();
    assertThat(KeyRotation.plan(List.of(key, next), dayBefore, POLICY, UUID::randomUUID).isEmpty())
        .as("made once")
        .isTrue();
    assertThat(KeyRotation.current(List.of(key, next), dayBefore)).contains(key);
    assertThat(KeyRotation.current(List.of(key, next), key.signUntil())).contains(next);
  }

  @Test
  void anOldKeyIsDeletedAfterItsGrace() {
    KeySchedule key = first();
    KeySchedule next =
        KeyRotation.plan(List.of(key), key.signUntil().minusSeconds(60), POLICY, UUID::randomUUID)
            .create()
            .getFirst();

    KeyRotation.Plan plan =
        KeyRotation.plan(List.of(key, next), key.publishUntil(), POLICY, UUID::randomUUID);

    assertThat(plan.delete()).containsExactly(key.kid());
    assertThat(plan.create()).isEmpty();
  }

  @Test
  void afterALongOutageANewKeySignsAtOnce() {
    KeySchedule key = first();
    Instant later = key.publishUntil().plus(Duration.ofDays(10));

    KeyRotation.Plan plan = KeyRotation.plan(List.of(key), later, POLICY, UUID::randomUUID);

    assertThat(plan.delete()).containsExactly(key.kid());
    assertThat(plan.create())
        .singleElement()
        .satisfies(k -> assertThat(k.signFrom()).isEqualTo(later));
  }

  @Test
  void schedulesAndPoliciesMustBeInOrder() {
    assertThatThrownBy(() -> new KeySchedule(UUID.randomUUID(), T0, T0, T0, T0))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() ->
            new RotationPolicy(Duration.ofDays(90), Duration.ofDays(1), Duration.ofMinutes(5)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static KeySchedule first() {
    return KeyRotation.plan(List.of(), T0, POLICY, UUID::randomUUID).create().getFirst();
  }
}
