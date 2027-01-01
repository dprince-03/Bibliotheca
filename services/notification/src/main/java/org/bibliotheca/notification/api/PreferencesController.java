package org.bibliotheca.notification.api;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.bibliotheca.notification.application.PreferenceStore;
import org.bibliotheca.notification.domain.Preferences;
import org.bibliotheca.notification.domain.QuietHours;
import org.bibliotheca.platform.problem.ProblemException;
import org.bibliotheca.platform.security.TokenClaims;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/**
 * The signed-in person's message preferences. Changes are JSON Merge Patch (RFC 7396); unknown
 * fields are refused, so a typo is not silently ignored.
 */
@RestController
class PreferencesController {

  private static final Set<String> FIELDS = Set.of("push", "email", "quiet_hours");
  private static final Set<String> QUIET_FIELDS = Set.of("start", "end", "time_zone");
  private static final Pattern TIME = Pattern.compile("([01][0-9]|2[0-3]):[0-5][0-9]");

  record QuietHoursBody(String start, String end, String timeZone) {}

  record PreferencesBody(boolean push, boolean email, QuietHoursBody quietHours) {

    static PreferencesBody of(Preferences p) {
      QuietHours q = p.quietHours();
      return new PreferencesBody(
          p.push(),
          p.email(),
          q == null
              ? null
              : new QuietHoursBody(q.start().toString(), q.end().toString(), q.zone().getId()));
    }
  }

  private final PreferenceStore store;

  PreferencesController(PreferenceStore store) {
    this.store = store;
  }

  @GetMapping("/v1/preferences")
  PreferencesBody get(@AuthenticationPrincipal Jwt token) {
    return PreferencesBody.of(store.of(TokenClaims.accountId(token)));
  }

  @PatchMapping("/v1/preferences")
  PreferencesBody change(@AuthenticationPrincipal Jwt token, @RequestBody JsonNode patch) {
    checkFields(patch, FIELDS);
    UUID account = TokenClaims.accountId(token);
    Preferences now = store.of(account);
    Preferences changed =
        new Preferences(
            flag(patch, "push", now.push()),
            flag(patch, "email", now.email()),
            quietHours(patch, now.quietHours()));
    store.save(account, changed);
    return PreferencesBody.of(changed);
  }

  private static boolean flag(JsonNode patch, String name, boolean current) {
    if (!patch.has(name)) {
      return current;
    }
    if (!patch.get(name).isBoolean()) {
      throw invalid("FIELD_INVALID", name + " must be true or false.");
    }
    return patch.get(name).asBoolean();
  }

  /** Null turns them off. A part left out keeps its value, as merge patch asks. */
  private static QuietHours quietHours(JsonNode patch, QuietHours current) {
    if (!patch.has("quiet_hours")) {
      return current;
    }
    JsonNode q = patch.get("quiet_hours");
    if (q.isNull()) {
      return null;
    }
    checkFields(q, QUIET_FIELDS);
    LocalTime start = time(q, "start", current == null ? null : current.start());
    LocalTime end = time(q, "end", current == null ? null : current.end());
    ZoneId zone = zone(q, current == null ? null : current.zone());
    if (start.equals(end)) {
      throw invalid("QUIET_HOURS_INVALID", "Quiet hours must start and end at different times.");
    }
    return new QuietHours(start, end, zone);
  }

  private static LocalTime time(JsonNode q, String name, LocalTime current) {
    if (!q.has(name) && current != null) {
      return current;
    }
    if (!q.path(name).isString() || !TIME.matcher(q.get(name).asString()).matches()) {
      throw invalid("QUIET_HOURS_INVALID", name + " must be a time such as 22:00.");
    }
    return LocalTime.parse(q.get(name).asString());
  }

  /** A named zone, not an offset: an offset would be an hour wrong after the clocks change. */
  private static ZoneId zone(JsonNode q, ZoneId current) {
    if (!q.has("time_zone") && current != null) {
      return current;
    }
    String name = q.path("time_zone").isString() ? q.get("time_zone").asString() : "";
    if (ZoneId.getAvailableZoneIds().contains(name)) {
      return ZoneId.of(name);
    }
    throw invalid("TIME_ZONE_INVALID", "time_zone must be a name such as Africa/Lagos.");
  }

  private static void checkFields(JsonNode patch, Set<String> allowed) {
    if (!patch.isObject()) {
      throw invalid("PATCH_INVALID", "Send a JSON object.");
    }
    for (String name : patch.propertyNames()) {
      if (!allowed.contains(name)) {
        throw invalid("FIELD_UNKNOWN", "Unknown field: " + name + ".");
      }
    }
  }

  private static ProblemException invalid(String code, String detail) {
    return new ProblemException(400, code, "Not a valid value", detail);
  }
}
