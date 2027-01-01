package org.bibliotheca.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class QuietHoursTest {

  private static final ZoneId LAGOS = ZoneId.of("Africa/Lagos"); // UTC+1 all year
  private final QuietHours night = new QuietHours(LocalTime.of(22, 0), LocalTime.of(7, 0), LAGOS);

  @Test
  void holdsAPushUntilMorningAcrossMidnight() {
    Instant sevenInLagos = Instant.parse("2027-01-02T06:00:00Z");
    assertThat(night.holdUntil(Instant.parse("2027-01-01T22:30:00Z"))).contains(sevenInLagos);
    assertThat(night.holdUntil(Instant.parse("2027-01-02T03:00:00Z"))).contains(sevenInLagos);
  }

  @Test
  void includesTheStartButNotTheEnd() {
    assertThat(night.holdUntil(Instant.parse("2027-01-01T20:59:59Z"))).isEmpty();
    assertThat(night.holdUntil(Instant.parse("2027-01-01T21:00:00Z"))).isPresent();
    assertThat(night.holdUntil(Instant.parse("2027-01-02T05:59:59Z"))).isPresent();
    assertThat(night.holdUntil(Instant.parse("2027-01-02T06:00:00Z"))).isEmpty();
  }

  @Test
  void worksWithinOneDay() {
    QuietHours nap = new QuietHours(LocalTime.of(13, 0), LocalTime.of(15, 0), LAGOS);
    assertThat(nap.holdUntil(Instant.parse("2027-01-01T12:30:00Z")))
        .contains(Instant.parse("2027-01-01T14:00:00Z"));
    assertThat(nap.holdUntil(Instant.parse("2027-01-01T22:00:00Z"))).isEmpty();
  }

  @Test
  void followsTheClocksWhenTheyChange() {
    QuietHours london =
        new QuietHours(LocalTime.of(22, 0), LocalTime.of(7, 0), ZoneId.of("Europe/London"));
    // The clocks go forward in the night of 28 March 2027, so 07:00 is 06:00 UTC.
    assertThat(london.holdUntil(Instant.parse("2027-03-27T23:00:00Z")))
        .contains(Instant.parse("2027-03-28T06:00:00Z"));
  }
}
