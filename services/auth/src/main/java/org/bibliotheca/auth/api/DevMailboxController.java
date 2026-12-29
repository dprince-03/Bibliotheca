package org.bibliotheca.auth.api;

import java.util.Map;
import org.bibliotheca.auth.domain.EmailAddress;
import org.bibliotheca.auth.infrastructure.StandInAccountMessages;
import org.bibliotheca.platform.problem.ProblemException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Local development only: the last message the notification stand-in would have sent to an address.
 * Exists only when {@code bibliotheca.auth.dev-mailbox} is true, which no shared environment sets.
 */
@RestController
@ConditionalOnProperty(prefix = "bibliotheca.auth", name = "dev-mailbox", havingValue = "true")
class DevMailboxController {

  private final StandInAccountMessages messages;

  DevMailboxController(StandInAccountMessages messages) {
    this.messages = messages;
  }

  @GetMapping("/v1/dev/mailbox")
  Map<String, Object> last(@RequestParam String email) {
    StandInAccountMessages.Sent sent =
        EmailAddress.parse(email)
            .flatMap(messages::last)
            .orElseThrow(
                () -> new ProblemException(404, "NOT_FOUND", "No message", "Nothing was sent."));
    return sent.link() == null
        ? Map.of("type", sent.type())
        : Map.of("type", sent.type(), "link", sent.link());
  }
}
