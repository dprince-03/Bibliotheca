package org.bibliotheca.notification.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.notification.domain.InboxItem;

/** The store of in-app messages. Every call names the account, so nobody reaches another's. */
public interface Inbox {

  /**
   * Adds the item unless one was already added for this event, so an event delivered twice shows
   * once.
   */
  void add(InboxItem item, UUID eventId);

  /**
   * @param before only items older than this one; null for the newest
   */
  List<InboxItem> newestFirst(UUID accountId, UUID before, int limit);

  long unread(UUID accountId);

  /**
   * Marks it read, or unread when {@code readAt} is null. Empty if the account has no such item.
   */
  Optional<InboxItem> mark(UUID accountId, UUID itemId, Instant readAt);

  /** Marks that item and every older one read; newer ones, which the person has not seen, stay. */
  void markReadUpTo(UUID accountId, UUID itemId, Instant readAt);

  void erase(UUID accountId);
}
