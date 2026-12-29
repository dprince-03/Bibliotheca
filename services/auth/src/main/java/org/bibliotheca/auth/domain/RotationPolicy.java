package org.bibliotheca.auth.domain;

import java.time.Duration;

/**
 * How signing keys rotate (docs/SECURITY_AND_PRIVACY.md, "Authentication").
 *
 * @param signingPeriod how long one key signs new tokens: 90 days
 * @param publishLead how long a key is in the key set before it signs, so caches fetch it first
 * @param publishGrace how long a key stays in the key set after it stops signing; longer than an
 *     access token lives, plus clock skew and caching
 */
public record RotationPolicy(Duration signingPeriod, Duration publishLead, Duration publishGrace) {

  public static final RotationPolicy DEFAULT =
      new RotationPolicy(Duration.ofDays(90), Duration.ofDays(1), Duration.ofDays(1));

  public RotationPolicy {
    if (signingPeriod.compareTo(publishLead) <= 0) {
      throw new IllegalArgumentException("the signing period must be longer than the lead");
    }
    if (publishGrace.compareTo(Duration.ofMinutes(15)) < 0) {
      throw new IllegalArgumentException("the grace must outlast a 10-minute access token");
    }
  }
}
