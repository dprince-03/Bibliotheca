package org.bibliotheca.notification.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bibliotheca.notification.application.Inbox;
import org.bibliotheca.notification.domain.InboxItem;
import org.bibliotheca.platform.problem.ProblemException;
import org.bibliotheca.platform.security.TokenClaims;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in person's in-app messages (contracts/openapi/notification/v1.yaml). */
@RestController
class InboxController {

  private static final int MAX_LIMIT = 200;

  record ItemBody(
      UUID id, String type, Map<String, String> payloadIds, Instant createdAt, Instant readAt) {

    static ItemBody of(InboxItem i) {
      return new ItemBody(i.id(), i.type(), i.payloadIds(), i.createdAt(), i.readAt());
    }
  }

  record InboxPage(List<ItemBody> items, String nextCursor, long unreadCount) {}

  record ReadChange(@NotNull Boolean read) {}

  record ReadUpTo(@NotNull UUID upTo) {}

  private final Inbox inbox;
  private final Clock clock;

  InboxController(Inbox inbox, Clock clock) {
    this.inbox = inbox;
    this.clock = clock;
  }

  @GetMapping("/v1/inbox")
  InboxPage list(
      @AuthenticationPrincipal Jwt token,
      @RequestParam(required = false) String cursor,
      @RequestParam(defaultValue = "50") int limit) {
    if (limit < 1 || limit > MAX_LIMIT) {
      throw new ProblemException(
          400, "VALIDATION_FAILED", "Invalid limit", "limit must be from 1 to 200.");
    }
    UUID account = TokenClaims.accountId(token);
    // One more than asked for, to know whether another page follows.
    List<InboxItem> found = inbox.newestFirst(account, position(cursor), limit + 1);
    List<InboxItem> page = found.size() > limit ? found.subList(0, limit) : found;
    return new InboxPage(
        page.stream().map(ItemBody::of).toList(),
        found.size() > limit ? page.getLast().id().toString() : null,
        inbox.unread(account));
  }

  @PatchMapping("/v1/inbox/{id}")
  ItemBody mark(
      @AuthenticationPrincipal Jwt token,
      @PathVariable UUID id,
      @Valid @RequestBody ReadChange change) {
    return inbox
        .mark(TokenClaims.accountId(token), id, change.read() ? clock.instant() : null)
        .map(ItemBody::of)
        .orElseThrow(
            () -> new ProblemException(404, "MESSAGE_NOT_FOUND", "No such message", "It is gone."));
  }

  /** "Mark all as read": up to the newest message the person was shown. */
  @PostMapping("/v1/inbox/reads")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void markUpTo(@AuthenticationPrincipal Jwt token, @Valid @RequestBody ReadUpTo body) {
    inbox.markReadUpTo(TokenClaims.accountId(token), body.upTo(), clock.instant());
  }

  /** The cursor is the last item of the page before. */
  private static UUID position(String cursor) {
    try {
      return cursor == null ? null : UUID.fromString(cursor);
    } catch (IllegalArgumentException e) {
      throw new ProblemException(
          400, "INVALID_CURSOR", "Invalid cursor", "Start again from the first page.");
    }
  }
}
