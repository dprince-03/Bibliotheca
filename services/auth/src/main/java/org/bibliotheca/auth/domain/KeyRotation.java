package org.bibliotheca.auth.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Decides which keys to create and delete. No I/O: the caller stores the plan. */
public final class KeyRotation {

  /** What to change. */
  public record Plan(List<KeySchedule> create, List<UUID> delete) {

    public boolean isEmpty() {
      return create.isEmpty() && delete.isEmpty();
    }
  }

  private KeyRotation() {}

  /**
   * @param keys every stored key
   * @param newKid makes the ID of a new key
   */
  public static Plan plan(
      List<KeySchedule> keys, Instant now, RotationPolicy policy, Supplier<UUID> newKid) {
    List<UUID> delete = new ArrayList<>();
    List<KeySchedule> kept = new ArrayList<>();
    for (KeySchedule key : keys) {
      if (now.isBefore(key.publishUntil())) {
        kept.add(key);
      } else {
        delete.add(key.kid());
      }
    }

    List<KeySchedule> create = new ArrayList<>();
    Optional<KeySchedule> current = current(kept, now);
    if (current.isEmpty()) {
      // First start, or nothing signed for a while: sign at once. Caches that hold the old key
      // set refuse the new tokens until they fetch it again (at most their cache time).
      create.add(schedule(newKid.get(), now, now, policy));
    } else {
      Instant handover = current.get().signUntil();
      boolean nextExists = kept.stream().anyMatch(k -> !k.signFrom().isBefore(handover));
      if (!nextExists && !now.isBefore(handover.minus(policy.publishLead()))) {
        create.add(schedule(newKid.get(), now, handover, policy));
      }
    }
    return new Plan(List.copyOf(create), List.copyOf(delete));
  }

  /** The key that signs now: of several, the one that started signing last. */
  public static Optional<KeySchedule> current(List<KeySchedule> keys, Instant now) {
    return keys.stream()
        .filter(k -> k.signsAt(now))
        .max(Comparator.comparing(KeySchedule::signFrom));
  }

  private static KeySchedule schedule(
      UUID kid, Instant publishFrom, Instant signFrom, RotationPolicy policy) {
    Instant signUntil = signFrom.plus(policy.signingPeriod());
    return new KeySchedule(
        kid, publishFrom, signFrom, signUntil, signUntil.plus(policy.publishGrace()));
  }
}
