package org.bibliotheca.notification.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.bibliotheca.notification.application.AccountMessages;
import org.bibliotheca.notification.application.EmailQueue.QueueUnavailable;
import org.bibliotheca.notification.domain.AccountMessageType;
import org.bibliotheca.platform.problem.ProblemException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** For auth only, with a service token (ADR 0022). The gateway routes nothing here. */
@RestController
class AccountMessagesController {

  record AccountMessage(
      @NotNull UUID accountId,
      @NotNull String type,
      @NotNull @Email @Size(max = 254) String email,
      @Size(max = 2048) String link) {

    /** The address and the link stay out of logs. */
    @Override
    public String toString() {
      return "AccountMessage[accountId=" + accountId + ", type=" + type + "]";
    }
  }

  private final AccountMessages messages;

  AccountMessagesController(AccountMessages messages) {
    this.messages = messages;
  }

  @PostMapping("/v1/internal/account-messages")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void send(@AuthenticationPrincipal Jwt caller, @Valid @RequestBody AccountMessage message) {
    Callers.only("auth", caller);
    AccountMessageType type =
        AccountMessageType.of(message.type())
            .orElseThrow(() -> invalid("MESSAGE_TYPE_UNKNOWN", "No message has this type."));
    if (type.hasLink() && message.link() == null) {
      throw invalid("LINK_REQUIRED", "This message needs a link.");
    }
    if (!type.hasLink() && message.link() != null) {
      throw invalid("LINK_NOT_ALLOWED", "This message has no link.");
    }
    try {
      messages.send(message.accountId(), type, message.email(), message.link());
    } catch (QueueUnavailable e) {
      throw new ProblemException(
          503, "QUEUE_UNAVAILABLE", "Try again later", "The message could not be queued.");
    }
  }

  private static ProblemException invalid(String code, String detail) {
    return new ProblemException(400, code, "Not a valid message", detail);
  }
}
