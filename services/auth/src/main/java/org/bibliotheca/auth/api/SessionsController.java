package org.bibliotheca.auth.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.auth.application.Sessions;
import org.bibliotheca.auth.application.SignInRefused;
import org.bibliotheca.auth.application.SwitchRefused;
import org.bibliotheca.platform.problem.ProblemException;
import org.bibliotheca.platform.problem.Problems;
import org.bibliotheca.platform.security.TokenClaims;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Sign-in, token refresh, sign-out, and the person's list of sessions (ACC-06). */
@RestController
class SessionsController {

  /**
   * {@code device_name} is optional, chosen by the app, such as "Firefox on Linux". {@code
   * device_token} is what an earlier two-step sign-in gave this device, if it was remembered.
   */
  record SignIn(String email, String password, String deviceName, String deviceToken) {}

  record Refresh(String refreshToken) {}

  record TwoStepCode(String challenge, String code, String deviceName, Boolean rememberDevice) {}

  record SessionView(
      String id,
      String deviceName,
      Instant signedInAt,
      Instant lastUsedAt,
      boolean twoStep,
      boolean current) {}

  record SessionList(List<SessionView> items) {}

  /** {@code tenant_id} null acts as a reader. */
  record TenantChoice(UUID tenantId) {}

  record SwitchedBody(
      String accessToken, String tokenType, long expiresIn, String tenantId, List<String> roles) {}

  record TenantRoles(String tenantId, List<String> roles) {}

  record RoleList(List<TenantRoles> items) {}

  /** Two-step sign-in is on: send a code with this challenge. */
  record ChallengeBody(boolean mfaRequired, String challenge, long expiresIn) {}

  /** The device fields are there only when this sign-in had the device remembered. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  record TokenPair(
      String sessionId,
      String accessToken,
      String tokenType,
      long expiresIn,
      String refreshToken,
      String deviceToken,
      Long deviceTokenExpiresIn) {

    static TokenPair of(Sessions.Tokens tokens) {
      return new TokenPair(
          tokens.sessionId().toString(),
          tokens.accessToken(),
          "Bearer",
          tokens.expiresIn(),
          tokens.refreshToken(),
          tokens.device() == null ? null : tokens.device().token(),
          tokens.device() == null ? null : tokens.device().expiresIn());
    }
  }

  private final Sessions sessions;

  SessionsController(Sessions sessions) {
    this.sessions = sessions;
  }

  /**
   * Public. 201: a new session, with its tokens. 202: the password was right and two-step sign-in
   * is on; send a code. Never cached, by any cache.
   */
  @PostMapping("/v1/sessions")
  ResponseEntity<?> signIn(@RequestBody SignIn body) {
    return switch (sessions.signIn(
        body.email(), body.password(), body.deviceName(), body.deviceToken())) {
      case Sessions.Tokens tokens -> created(tokens);
      case Sessions.Challenge challenge ->
          ResponseEntity.accepted()
              .cacheControl(CacheControl.noStore())
              .body(new ChallengeBody(true, challenge.token(), challenge.expiresIn()));
    };
  }

  /** Public: the challenge is the proof of the password. */
  @PostMapping("/v1/sessions/two-step")
  ResponseEntity<TokenPair> twoStep(@RequestBody TwoStepCode body) {
    return created(
        sessions.completeTwoStep(
            body.challenge(),
            body.code(),
            body.deviceName(),
            Boolean.TRUE.equals(body.rememberDevice())));
  }

  private static ResponseEntity<TokenPair> created(Sessions.Tokens tokens) {
    return ResponseEntity.created(URI.create("/v1/sessions/" + tokens.sessionId()))
        .cacheControl(CacheControl.noStore())
        .body(TokenPair.of(tokens));
  }

  /** Public: the refresh token is the proof. The old refresh token stops working. */
  @PostMapping("/v1/tokens")
  ResponseEntity<TokenPair> refresh(@RequestBody Refresh body) {
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore())
        .body(TokenPair.of(sessions.refresh(body.refreshToken())));
  }

  /** Signs out of the session the token belongs to. */
  @DeleteMapping("/v1/sessions/current")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void signOut(@AuthenticationPrincipal Jwt token) {
    sessions.signOut(TokenClaims.accountId(token), currentSession(token));
  }

  /**
   * The person's sessions that still work. {@code /v1/sessions} is a public path (for sign-in), so
   * this checks for a token itself; never cached.
   */
  @GetMapping("/v1/sessions")
  ResponseEntity<SessionList> list(@AuthenticationPrincipal Jwt token) {
    if (token == null) {
      throw new ProblemException(
          401, "UNAUTHENTICATED", "Sign in first", "This needs a signed-in person.");
    }
    UUID current = currentSession(token);
    List<SessionView> items =
        sessions.list(TokenClaims.accountId(token)).stream()
            .map(s ->
                new SessionView(
                    s.id().toString(),
                    s.deviceName(),
                    s.signedInAt(),
                    s.lastUsedAt(),
                    s.twoStep(),
                    s.id().equals(current)))
            .toList();
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new SessionList(items));
  }

  /** Signs out one of the person's own sessions; 204 even if it was not theirs or had ended. */
  @DeleteMapping("/v1/sessions/{sessionId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void signOutOne(@AuthenticationPrincipal Jwt token, @PathVariable UUID sessionId) {
    sessions.signOut(TokenClaims.accountId(token), sessionId);
  }

  /** "Sign out everywhere else": every session but this one. */
  @PostMapping("/v1/sessions/others/removals")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void signOutOthers(@AuthenticationPrincipal Jwt token) {
    sessions.signOutOthers(TokenClaims.accountId(token), currentSession(token));
  }

  /**
   * The account switcher (ACC-10): this session now acts for the tenant, or as a reader. The answer
   * is a new access token; the refresh token keeps working and keeps the choice.
   */
  @PutMapping("/v1/sessions/current/tenant")
  ResponseEntity<SwitchedBody> switchTenant(
      @AuthenticationPrincipal Jwt token, @RequestBody TenantChoice body) {
    Sessions.Switched switched =
        sessions.switchTenant(TokenClaims.accountId(token), currentSession(token), body.tenantId());
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore())
        .body(
            new SwitchedBody(
                switched.accessToken(),
                "Bearer",
                switched.expiresIn(),
                switched.tenantId() == null ? null : switched.tenantId().toString(),
                switched.roles()));
  }

  /** The tenants the person holds roles in, for the account switcher. */
  @GetMapping("/v1/me/roles")
  RoleList roles(@AuthenticationPrincipal Jwt token) {
    return new RoleList(
        sessions.tenants(TokenClaims.accountId(token)).entrySet().stream()
            .map(e -> new TenantRoles(e.getKey().toString(), e.getValue()))
            .toList());
  }

  @ExceptionHandler(SwitchRefused.class)
  ResponseEntity<ProblemDetail> switchRefused(SwitchRefused e, HttpServletRequest request) {
    ProblemDetail problem =
        switch (e.reason()) {
          case NO_ROLE_IN_TENANT ->
              Problems.create(
                  HttpStatus.FORBIDDEN,
                  "NO_ROLE_IN_TENANT",
                  "No role here",
                  "You have no role in this organisation.");
          case TWO_STEP_REQUIRED ->
              Problems.create(
                  HttpStatus.FORBIDDEN,
                  "TWO_STEP_REQUIRED",
                  "Two-step sign-in needed",
                  "Turn on two-step sign-in, then sign in again, to act for an organisation.");
          case SESSION_ENDED ->
              Problems.create(
                  HttpStatus.UNAUTHORIZED,
                  "SESSION_ENDED",
                  "Sign in again",
                  "This session has ended.");
        };
    return ResponseEntity.status(problem.getStatus())
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(Problems.complete(problem, request.getRequestURI()));
  }

  private static UUID currentSession(Jwt token) {
    String sessionId = token.getClaimAsString("sid");
    if (sessionId == null) {
      throw new ProblemException(
          400, "NOT_A_SESSION_TOKEN", "Not a session token", "This token has no session.");
    }
    return UUID.fromString(sessionId);
  }

  /**
   * Built here, not by the platform's handler, because a 429 must carry {@code Retry-After}
   * (docs/API.md).
   */
  @ExceptionHandler(SignInRefused.class)
  ResponseEntity<ProblemDetail> refused(SignInRefused e, HttpServletRequest request) {
    ProblemDetail problem =
        switch (e.reason()) {
          case SIGN_IN_FAILED ->
              Problems.create(
                  HttpStatus.UNAUTHORIZED,
                  "SIGN_IN_FAILED",
                  "Sign-in failed",
                  "The email address or password is wrong.");
          case SIGN_IN_LOCKED ->
              Problems.create(
                  HttpStatus.TOO_MANY_REQUESTS,
                  "SIGN_IN_LOCKED",
                  "Too many attempts",
                  "Too many failed sign-ins for this address. Try again later.");
          case ACCOUNT_SUSPENDED ->
              Problems.create(
                  HttpStatus.FORBIDDEN,
                  "ACCOUNT_SUSPENDED",
                  "Account suspended",
                  "This account is suspended.");
          case REFRESH_TOKEN_INVALID ->
              Problems.create(
                  HttpStatus.UNAUTHORIZED,
                  "REFRESH_TOKEN_INVALID",
                  "Sign in again",
                  "This session has ended.");
          case MFA_CHALLENGE_INVALID ->
              Problems.create(
                  HttpStatus.UNAUTHORIZED,
                  "MFA_CHALLENGE_INVALID",
                  "Sign in again",
                  "This sign-in has expired. Enter your password again.");
          case MFA_CODE_INVALID ->
              Problems.create(
                  HttpStatus.UNAUTHORIZED,
                  "MFA_CODE_INVALID",
                  "Wrong code",
                  "The code is wrong or was already used.");
          case MFA_LOCKED ->
              Problems.create(
                  HttpStatus.TOO_MANY_REQUESTS,
                  "MFA_LOCKED",
                  "Too many attempts",
                  "Too many wrong codes for this account. Try again later.");
        };
    ResponseEntity.BodyBuilder response =
        ResponseEntity.status(problem.getStatus())
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .cacheControl(CacheControl.noStore());
    if (e.retryAfter() != null) {
      response.header(
          HttpHeaders.RETRY_AFTER, Long.toString(Math.max(1, e.retryAfter().toSeconds())));
    }
    return response.body(Problems.complete(problem, request.getRequestURI()));
  }
}
