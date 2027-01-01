package org.bibliotheca.auth.infrastructure;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.bibliotheca.auth.domain.SignInThrottle;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Removes rows that no longer decide anything. Anyone can add a row of failures by signing in with
 * a made-up address, so without this the table would grow for ever.
 */
@Component
public class CleanUp {

  private static final Duration EXPIRED_FOR = Duration.ofDays(1);
  private static final Duration ENDED_ROLES_KEPT_FOR = Duration.ofDays(90);

  private final JdbcTemplate jdbc;
  private final SignInThrottle throttle;
  private final Clock clock;

  CleanUp(JdbcTemplate jdbc, SignInThrottle throttle, Clock clock) {
    this.jdbc = jdbc;
    this.throttle = throttle;
    this.clock = clock;
  }

  @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT1H")
  public void run() {
    Instant now = clock.instant();
    jdbc.update(
        "delete from sign_in_failures where first_failed_at < ?"
            + " and (locked_until is null or locked_until < ?)",
        Timestamp.from(now.minus(throttle.window())),
        Timestamp.from(now));
    Timestamp expired = Timestamp.from(now.minus(EXPIRED_FOR));
    jdbc.update("delete from mfa_challenges where expires_at < ?", expired);
    jdbc.update("delete from trusted_devices where expires_at < ?", expired);
    jdbc.update("delete from password_resets where expires_at < ?", expired);
    // Kept until no late event about the grant can still come.
    jdbc.update(
        "delete from role_grants where revoked_at < ?",
        Timestamp.from(now.minus(ENDED_ROLES_KEPT_FOR)));
    jdbc.update("delete from email_verifications where expires_at < ?", expired);
  }
}
