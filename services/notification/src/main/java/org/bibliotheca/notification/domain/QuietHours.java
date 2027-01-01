package org.bibliotheca.notification.domain;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

/**
 * The hours a person's phone stays silent, in their own time zone. They may pass midnight (22:00 to
 * 07:00). Only push waits for them: an email or an in-app message makes no sound.
 *
 * @param start included
 * @param end not included; never equal to the start
 */
public record QuietHours(LocalTime start, LocalTime end, ZoneId zone) {

  public QuietHours {
    if (start.equals(end)) {
      throw new IllegalArgumentException("quiet hours must start and end at different times");
    }
  }

  /** When a push may go: empty if now is fine, else the moment quiet hours end. */
  public Optional<Instant> holdUntil(Instant now) {
    ZonedDateTime local = now.atZone(zone);
    LocalTime time = local.toLocalTime();
    boolean passesMidnight = start.isAfter(end);
    boolean quiet =
        passesMidnight
            ? !time.isBefore(start) || time.isBefore(end)
            : !time.isBefore(start) && time.isBefore(end);
    if (!quiet) {
      return Optional.empty();
    }
    boolean endsTomorrow = passesMidnight && !time.isBefore(start);
    return Optional.of(
        local.toLocalDate().plusDays(endsTomorrow ? 1 : 0).atTime(end).atZone(zone).toInstant());
  }
}
