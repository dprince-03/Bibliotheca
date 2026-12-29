package org.bibliotheca.auth.domain;

import java.time.Duration;
import java.time.Instant;

/**
 * How long tokens and sessions last (docs/SECURITY_AND_PRIVACY.md).
 *
 * @param accessToken an access token's life: 10 minutes
 * @param idle a session ends if its refresh token is not used for this long
 * @param absolute a session ends this long after sign-in, used or not
 */
public record SessionPolicy(Duration accessToken, Duration idle, Duration absolute) {

  public static final SessionPolicy DEFAULT =
      new SessionPolicy(Duration.ofMinutes(10), Duration.ofDays(30), Duration.ofDays(90));

  public SessionPolicy {
    if (accessToken.compareTo(Duration.ofMinutes(15)) > 0) {
      throw new IllegalArgumentException("access tokens are short-lived: at most 15 minutes");
    }
    if (idle.compareTo(absolute) > 0) {
      throw new IllegalArgumentException("the idle limit cannot outlast the session");
    }
  }

  /** Whether a session signed in at {@code started} and last used at {@code lastUsed} is over. */
  public boolean ended(Instant started, Instant lastUsed, Instant now) {
    return !now.isBefore(started.plus(absolute)) || !now.isBefore(lastUsed.plus(idle));
  }
}
