package org.bibliotheca.auth.api;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.bibliotheca.auth.application.TwoStep;
import org.bibliotheca.auth.application.TwoStepRefused;
import org.bibliotheca.platform.problem.Problems;
import org.bibliotheca.platform.security.TokenClaims;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * The signed-in person's two-step sign-in (ACC-03, ACC-04). Every call needs a token. Secrets and
 * backup codes are shown once and never cached.
 */
@RestController
class MfaController {

  record Code(String code) {}

  record Status(boolean totp, int backupCodesLeft) {}

  record Setup(String secret, String otpauthUri) {}

  record Codes(List<String> backupCodes) {}

  private final TwoStep twoStep;

  MfaController(TwoStep twoStep) {
    this.twoStep = twoStep;
  }

  @GetMapping("/v1/mfa")
  Status status(@AuthenticationPrincipal Jwt token) {
    TwoStep.Status status = twoStep.status(TokenClaims.accountId(token));
    return new Status(status.on(), status.backupCodesLeft());
  }

  /** Starts set-up. The person adds the secret to their app, then confirms with a code. */
  @PostMapping("/v1/mfa/totp")
  ResponseEntity<Setup> start(@AuthenticationPrincipal Jwt token) {
    TwoStep.Setup setup = twoStep.start(TokenClaims.accountId(token));
    return ResponseEntity.status(201)
        .cacheControl(CacheControl.noStore())
        .body(new Setup(setup.secret(), setup.uri()));
  }

  /** Turns it on, and gives the backup codes. */
  @PostMapping("/v1/mfa/totp/confirmations")
  ResponseEntity<Codes> confirm(@AuthenticationPrincipal Jwt token, @RequestBody Code body) {
    return noStore(new Codes(twoStep.confirm(TokenClaims.accountId(token), body.code())));
  }

  /** Turns it off, with an app or backup code. */
  @PostMapping("/v1/mfa/totp/removals")
  ResponseEntity<Void> turnOff(@AuthenticationPrincipal Jwt token, @RequestBody Code body) {
    twoStep.turnOff(TokenClaims.accountId(token), body.code());
    return ResponseEntity.noContent().build();
  }

  /** New backup codes, with an app or backup code; the old ones stop working. */
  @PostMapping("/v1/mfa/backup-codes")
  ResponseEntity<Codes> replaceCodes(@AuthenticationPrincipal Jwt token, @RequestBody Code body) {
    return noStore(
        new Codes(twoStep.replaceBackupCodes(TokenClaims.accountId(token), body.code())));
  }

  /** Built here: a handler that throws would not reach the platform's problem handler. */
  @ExceptionHandler(TwoStepRefused.class)
  ResponseEntity<ProblemDetail> refused(TwoStepRefused e, HttpServletRequest request) {
    ProblemDetail problem =
        switch (e.reason()) {
          case MFA_CODE_INVALID ->
              Problems.create(
                  HttpStatus.BAD_REQUEST,
                  "MFA_CODE_INVALID",
                  "Wrong code",
                  "The code is wrong or was already used.");
          case MFA_ALREADY_ON ->
              Problems.create(
                  HttpStatus.CONFLICT, "MFA_ALREADY_ON", "Already on", "Two-step sign-in is on.");
          case MFA_NOT_ON ->
              Problems.create(
                  HttpStatus.CONFLICT,
                  "MFA_NOT_ON",
                  "Not on",
                  "Two-step sign-in is not on, or set-up was not started.");
        };
    return ResponseEntity.status(problem.getStatus())
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(Problems.complete(problem, request.getRequestURI()));
  }

  private static <T> ResponseEntity<T> noStore(T body) {
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
  }
}
