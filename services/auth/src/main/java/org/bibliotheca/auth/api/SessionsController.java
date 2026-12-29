package org.bibliotheca.auth.api;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.UUID;
import org.bibliotheca.auth.application.Sessions;
import org.bibliotheca.auth.application.SignInRefused;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Sign-in, token refresh and sign-out (ACC-06). */
@RestController
class SessionsController {

  record SignIn(String email, String password) {}

  record Refresh(String refreshToken) {}

  record TwoStepCode(String challenge, String code) {}

  /** Two-step sign-in is on: send a code with this challenge. */
  record ChallengeBody(boolean mfaRequired, String challenge, long expiresIn) {}

  record TokenPair(
      String sessionId, String accessToken, String tokenType, long expiresIn, String refreshToken) {

    static TokenPair of(Sessions.Tokens tokens) {
      return new TokenPair(
          tokens.sessionId().toString(),
          tokens.accessToken(),
          "Bearer",
          tokens.expiresIn(),
          tokens.refreshToken());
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
    return switch (sessions.signIn(body.email(), body.password())) {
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
    return created(sessions.completeTwoStep(body.challenge(), body.code()));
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
    String sessionId = token.getClaimAsString("sid");
    if (sessionId == null) {
      throw new ProblemException(
          400, "NOT_A_SESSION_TOKEN", "Not a session token", "This token has no session.");
    }
    sessions.signOut(TokenClaims.accountId(token), UUID.fromString(sessionId));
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
