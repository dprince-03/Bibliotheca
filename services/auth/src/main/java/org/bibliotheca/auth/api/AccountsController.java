package org.bibliotheca.auth.api;

import org.bibliotheca.auth.application.Accounts;
import org.bibliotheca.auth.application.Background;
import org.bibliotheca.auth.application.PasswordRefused;
import org.bibliotheca.auth.application.PasswordResets;
import org.bibliotheca.auth.application.SignUpRefused;
import org.bibliotheca.platform.problem.ProblemException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sign-up and email verification (ACC-01). All public: the person has no token yet. Answers never
 * say whether an address has an account, and links are made in the background, so how long an
 * answer takes does not say it either.
 */
@RestController
class AccountsController {

  record SignUp(String email, String password) {}

  record LinkRequest(String email) {}

  record Verification(String token) {}

  record Reset(String token, String password) {}

  private final Accounts accounts;
  private final PasswordResets resets;
  private final Background background;

  AccountsController(Accounts accounts, PasswordResets resets, Background background) {
    this.accounts = accounts;
    this.resets = resets;
    this.background = background;
  }

  /** 202 whether the address is new or taken; an email tells the person which. */
  @PostMapping("/v1/accounts")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void signUp(@RequestBody SignUp body) {
    try {
      accounts.register(body.email(), body.password());
    } catch (SignUpRefused e) {
      throw new ProblemException(400, e.code(), "Sign-up refused", e.getMessage());
    }
  }

  /** Sends a new link if the address has an unverified account; 202 either way. */
  @PostMapping("/v1/email-verification-links")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void sendLink(@RequestBody LinkRequest body) {
    background.run(() -> accounts.resendVerification(body.email()));
  }

  @PostMapping("/v1/email-verifications")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void verify(@RequestBody Verification body) {
    if (!accounts.verifyEmail(body.token())) {
      // One answer for unknown, used, expired and replaced links: none helps a guesser.
      throw new ProblemException(
          400,
          "VERIFICATION_LINK_INVALID",
          "Verification link not valid",
          "This link has expired or was already used. Ask for a new one.");
    }
  }

  /** Emails a reset link if the address has an account; 202 either way (ACC-05). */
  @PostMapping("/v1/password-reset-links")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void sendResetLink(@RequestBody LinkRequest body) {
    background.run(() -> resets.sendLink(body.email()));
  }

  /** Sets a new password and signs out every session. */
  @PostMapping("/v1/password-resets")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void reset(@RequestBody Reset body) {
    boolean done;
    try {
      done = resets.reset(body.token(), body.password());
    } catch (PasswordRefused e) {
      throw new ProblemException(400, e.code(), "Password refused", e.getMessage());
    }
    if (!done) {
      throw new ProblemException(
          400,
          "RESET_LINK_INVALID",
          "Reset link not valid",
          "This link has expired or was already used. Ask for a new one.");
    }
  }
}
