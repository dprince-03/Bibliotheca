package org.bibliotheca.users.api;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Instant;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.platform.problem.Problems;
import org.bibliotheca.platform.security.TokenClaims;
import org.bibliotheca.users.application.Change;
import org.bibliotheca.users.application.Deletions;
import org.bibliotheca.users.application.Me;
import org.bibliotheca.users.application.People;
import org.bibliotheca.users.application.ProfileRefused;
import org.bibliotheca.users.domain.Preferences;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/**
 * The signed-in person's own account, profile and preferences. Changes are JSON Merge Patch (RFC
 * 7396): a field left out is kept, null clears it. Unknown fields are refused, so a typo is not
 * silently ignored.
 */
@RestController
class MeController {

  record MeBody(
      String accountId, String status, String displayName, String language, String country) {

    static MeBody of(People.Person p) {
      return new MeBody(
          p.accountId().toString(),
          p.status().code(),
          p.profile().displayName(),
          p.profile().language(),
          p.profile().country());
    }
  }

  record PreferencesBody(
      boolean lowDataMode,
      String theme,
      String textSize,
      boolean dyslexiaFont,
      boolean reduceMotion) {

    static PreferencesBody of(Preferences p) {
      return new PreferencesBody(
          p.lowDataMode(), p.theme(), p.textSize(), p.dyslexiaFont(), p.reduceMotion());
    }
  }

  private static final Set<String> PROFILE_FIELDS = Set.of("display_name", "language", "country");
  private static final Set<String> PREFERENCE_FIELDS =
      Set.of("low_data_mode", "theme", "text_size", "dyslexia_font", "reduce_motion");

  record DeletionBody(Instant requestedAt, Instant eraseAt) {}

  private final Me me;
  private final Deletions deletions;

  MeController(Me me, Deletions deletions) {
    this.me = me;
    this.deletions = deletions;
  }

  @GetMapping("/v1/me")
  MeBody get(@AuthenticationPrincipal Jwt token) {
    return MeBody.of(me.get(account(token)));
  }

  @PatchMapping("/v1/me")
  MeBody change(@AuthenticationPrincipal Jwt token, @RequestBody JsonNode patch) {
    checkFields(patch, PROFILE_FIELDS);
    return MeBody.of(
        me.changeProfile(
            account(token),
            new Me.ProfileChange(
                text(patch, "display_name"), text(patch, "language"), text(patch, "country"))));
  }

  @GetMapping("/v1/me/preferences")
  PreferencesBody preferences(@AuthenticationPrincipal Jwt token) {
    return PreferencesBody.of(me.get(account(token)).preferences());
  }

  @PatchMapping("/v1/me/preferences")
  PreferencesBody changePreferences(
      @AuthenticationPrincipal Jwt token, @RequestBody JsonNode patch) {
    checkFields(patch, PREFERENCE_FIELDS);
    return PreferencesBody.of(
        me.changePreferences(
                account(token),
                new Me.PreferencesChange(
                    flag(patch, "low_data_mode"),
                    text(patch, "theme"),
                    text(patch, "text_size"),
                    flag(patch, "dyslexia_font"),
                    flag(patch, "reduce_motion")))
            .preferences());
  }

  /**
   * Asks for the account to be deleted (ACC-07): erased after 30 days unless cancelled. 202: the
   * work happens later. Asking again gives the same dates.
   */
  @PostMapping("/v1/me/deletion")
  ResponseEntity<DeletionBody> requestDeletion(@AuthenticationPrincipal Jwt token) {
    People.Deletion d = deletions.request(account(token));
    return ResponseEntity.accepted()
        .location(URI.create("/v1/me/deletion"))
        .body(new DeletionBody(d.requestedAt(), d.eraseAt()));
  }

  @GetMapping("/v1/me/deletion")
  DeletionBody deletion(@AuthenticationPrincipal Jwt token) {
    return deletions
        .pending(account(token))
        .map(d -> new DeletionBody(d.requestedAt(), d.eraseAt()))
        .orElseThrow(() -> new ProfileRefused("NO_DELETION_PENDING", "No deletion is pending."));
  }

  /** Cancels a pending deletion; the account is as it was before. */
  @DeleteMapping("/v1/me/deletion")
  ResponseEntity<Void> cancelDeletion(@AuthenticationPrincipal Jwt token) {
    if (!deletions.cancel(account(token))) {
      throw new ProfileRefused("NO_DELETION_PENDING", "No deletion is pending.");
    }
    return ResponseEntity.noContent().build();
  }

  /** Built here: a handler that throws would not reach the platform's problem handler. */
  @ExceptionHandler(ProfileRefused.class)
  ResponseEntity<ProblemDetail> refused(ProfileRefused e, HttpServletRequest request) {
    ProblemDetail problem =
        switch (e.code()) {
          case "ACCOUNT_DELETED" ->
              Problems.create(HttpStatus.NOT_FOUND, e.code(), "Account deleted", e.getMessage());
          case "NO_DELETION_PENDING" ->
              Problems.create(HttpStatus.NOT_FOUND, e.code(), "No deletion", e.getMessage());
          default ->
              Problems.create(
                  HttpStatus.BAD_REQUEST, e.code(), "Not a valid value", e.getMessage());
        };
    return ResponseEntity.status(problem.getStatus())
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(Problems.complete(problem, request.getRequestURI()));
  }

  private static UUID account(Jwt token) {
    return TokenClaims.accountId(token);
  }

  private static void checkFields(JsonNode patch, Set<String> allowed) {
    if (patch == null || !patch.isObject()) {
      throw new ProfileRefused("PATCH_INVALID", "Send a JSON object.");
    }
    for (Iterator<String> names = patch.propertyNames().iterator(); names.hasNext(); ) {
      String name = names.next();
      if (!allowed.contains(name)) {
        throw new ProfileRefused("FIELD_UNKNOWN", "Unknown field: " + name + ".");
      }
    }
  }

  private static Change<String> text(JsonNode patch, String name) {
    if (!patch.has(name)) {
      return Change.keep();
    }
    JsonNode value = patch.get(name);
    if (value.isNull()) {
      return Change.to(null);
    }
    if (!value.isString()) {
      throw new ProfileRefused("FIELD_INVALID", name + " must be text.");
    }
    return Change.to(value.asString());
  }

  private static Change<Boolean> flag(JsonNode patch, String name) {
    if (!patch.has(name)) {
      return Change.keep();
    }
    JsonNode value = patch.get(name);
    if (value.isNull()) {
      return Change.to(null);
    }
    if (!value.isBoolean()) {
      throw new ProfileRefused("FIELD_INVALID", name + " must be true or false.");
    }
    return Change.to(value.asBoolean());
  }
}
