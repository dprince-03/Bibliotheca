package org.bibliotheca.notification.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.bibliotheca.notification.application.EmailQueue.QueueUnavailable;
import org.bibliotheca.notification.application.Invitations;
import org.bibliotheca.platform.problem.ProblemException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** For library only, with a service token (ADR 0022). The gateway routes nothing here. */
@RestController
class InvitationMessagesController {

  record InvitationMessage(
      @NotNull @Pattern(regexp = "staff_invitation") String type,
      @NotNull @Email @Size(max = 254) String email,
      @NotNull @Size(max = 2048) @Pattern(regexp = "https?://[^\\s\"<>]+") String link,
      @NotBlank @Size(max = 120) @Pattern(regexp = "[^\\p{Cc}\\p{Cf}\\u2028\\u2029]*")
          String tenantName,
      @NotNull @Pattern(regexp = "manager|librarian|school_librarian|teacher") String role) {

    /** The address and the link stay out of logs. */
    @Override
    public String toString() {
      return "InvitationMessage[type=" + type + "]";
    }
  }

  private final Invitations invitations;

  InvitationMessagesController(Invitations invitations) {
    this.invitations = invitations;
  }

  @PostMapping("/v1/internal/invitation-messages")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void send(@AuthenticationPrincipal Jwt caller, @Valid @RequestBody InvitationMessage message) {
    Callers.only("library", caller);
    try {
      invitations.toStaff(message.email(), message.link(), message.tenantName(), message.role());
    } catch (QueueUnavailable e) {
      throw new ProblemException(
          503, "QUEUE_UNAVAILABLE", "Try again later", "The message could not be queued.");
    }
  }
}
