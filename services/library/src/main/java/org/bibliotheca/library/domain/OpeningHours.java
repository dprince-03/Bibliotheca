package org.bibliotheca.library.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * When a branch is open, in local time. A day with no periods is closed.
 *
 * @param days the periods of each day, by its lower-case name, in order
 */
public record OpeningHours(Map<String, List<Period>> days) {

  public record Period(String opens, String closes) {}

  private static final List<String> DAYS =
      List.of("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday");
  private static final int MAX_PERIODS = 4;
  private static final Pattern TIME = Pattern.compile("([01][0-9]|2[0-3]):[0-5][0-9]");

  /** After the constants above, which the constructor uses. */
  public static final OpeningHours NONE = new OpeningHours(Map.of());

  public OpeningHours {
    if (days == null) {
      days = Map.of();
    }
    if (!DAYS.containsAll(days.keySet())) {
      throw invalid();
    }
    Map<String, List<Period>> ordered = new LinkedHashMap<>();
    for (String day : DAYS) {
      List<Period> periods = days.get(day);
      if (periods != null && !periods.isEmpty()) {
        check(periods);
        ordered.put(day, List.copyOf(periods));
      }
    }
    days = Collections.unmodifiableMap(ordered);
  }

  private static void check(List<Period> periods) {
    if (periods.size() > MAX_PERIODS) {
      throw invalid();
    }
    String last = ""; // HH:MM sorts as text
    for (Period p : periods) {
      if (p == null
          || p.opens() == null
          || p.closes() == null
          || !TIME.matcher(p.opens()).matches()
          || !(TIME.matcher(p.closes()).matches() || p.closes().equals("24:00"))
          || p.opens().compareTo(last) < 0
          || p.closes().compareTo(p.opens()) <= 0) {
        throw invalid();
      }
      last = p.closes();
    }
  }

  private static InvalidValue invalid() {
    return new InvalidValue(
        "OPENING_HOURS_INVALID",
        "Use day names with up to "
            + MAX_PERIODS
            + " periods each, in order, such as 09:00 to 17:00.");
  }
}
