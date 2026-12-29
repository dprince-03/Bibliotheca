package org.bibliotheca.auth.domain;

import java.time.Duration;
import java.time.Instant;

/**
 * Slows down password guessing (docs/SECURITY_AND_PRIVACY.md, "Sign-in throttling"). Failures are
 * counted per address, whether or not it has an account, so a lockout never shows that an account
 * exists. The gateway limits each IP address separately.
 *
 * @param maxFailures failures within the window that lock the address
 * @param window how long failures are counted together
 * @param lock how long a locked address is refused, even with the right password
 */
public record SignInThrottle(int maxFailures, Duration window, Duration lock) {

  public static final SignInThrottle DEFAULT =
      new SignInThrottle(10, Duration.ofMinutes(15), Duration.ofMinutes(15));

  /** Failures so far for one address; {@link #NONE} when there are none. */
  public record Failures(int count, Instant firstAt, Instant lockedUntil) {

    public static final Failures NONE = new Failures(0, null, null);

    public boolean lockedAt(Instant now) {
      return lockedUntil != null && now.isBefore(lockedUntil);
    }
  }

  /** The failures after one more, and whether that one locked the address. */
  public record AfterFailure(Failures failures, boolean justLocked) {}

  public AfterFailure fail(Failures before, Instant now) {
    boolean fresh = before.firstAt() == null || !now.isBefore(before.firstAt().plus(window));
    int count = fresh ? 1 : before.count() + 1;
    Instant firstAt = fresh ? now : before.firstAt();
    if (count >= maxFailures && !before.lockedAt(now)) {
      return new AfterFailure(new Failures(count, firstAt, now.plus(lock)), true);
    }
    return new AfterFailure(new Failures(count, firstAt, before.lockedUntil()), false);
  }
}
