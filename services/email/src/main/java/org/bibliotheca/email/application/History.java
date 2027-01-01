package org.bibliotheca.email.application;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** How long the delivery history is kept. */
@Service
public class History {

  /** Long enough to answer "I never got it" (proposed 2027-01-01). */
  public static final Duration KEPT = Duration.ofDays(90);

  private final Deliveries deliveries;
  private final Clock clock;

  History(Deliveries deliveries, Clock clock) {
    this.deliveries = deliveries;
    this.clock = clock;
  }

  /** The account was deleted after its 30-day wait. */
  public void erase(UUID accountId) {
    deliveries.erase(accountId);
  }

  /**
   * @return how many old rows were removed
   */
  public int removeOld() {
    return deliveries.removeBefore(clock.instant().minus(KEPT));
  }
}
